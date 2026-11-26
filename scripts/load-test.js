import http from 'k6/http';
import { check, sleep } from 'k6';

const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
const endpoints = ['tokenbucket', 'leakybucket', 'fixedwindow', 'slidingwindow'];
const limit = 10;
const windowSeconds = 60;
const thresholds = {
  checks: ['rate==1'],
  http_req_failed: ['rate==0'],
};

for (const endpoint of endpoints) {
  for (const status of [200, 429]) {
    const tags = `endpoint:${endpoint},phase:load,status:${status}`;
    thresholds[`http_reqs{${tags}}`] = ['count>0'];
    thresholds[`http_req_duration{${tags}}`] = ['p(95)<500'];
  }
}

export const options = {
  vus: Number(__ENV.VUS || 20),
  duration: __ENV.DURATION || '60s',
  setupTimeout: '4m',
  batch: limit * 2,
  batchPerHost: limit * 2,
  thresholds,
};

http.setResponseCallback(http.expectedStatuses(200, 429));

function params(endpoint, phase) {
  return { tags: { endpoint, phase }, timeout: '5s', redirects: 0 };
}

function validate(response, endpoint, phase) {
  const tags = { endpoint, phase };
  check(response, {
    'status is 200 or 429': (r) => r.status === 200 || r.status === 429,
    'remaining capacity is numeric and within limit': (r) =>
      /^\d+(\.\d+)?([eE][+-]?\d+)?$/.test(r.headers['X-Ratelimit-Remaining']) &&
      Number(r.headers['X-Ratelimit-Remaining']) <= limit,
  }, tags);

  if (response.status === 429) {
    const valid = check(response, {
      'throttled request has zero remaining capacity': (r) =>
        Number(r.headers['X-Ratelimit-Remaining']) === 0,
      'Retry-After is between 1 and 60 seconds': (r) =>
        /^\d+$/.test(r.headers['Retry-After']) &&
        Number(r.headers['Retry-After']) >= 1 &&
        Number(r.headers['Retry-After']) <= windowSeconds,
      '429 has the expected error JSON': (r) => {
        try {
          const body = r.json();
          return body.status === 429 && body.error === 'Too Many Requests' &&
            body.message === 'Rate limit exceeded';
        } catch {
          return false;
        }
      },
    }, tags);
    if (!valid) {
      console.error(`${endpoint}: invalid 429; remaining=${response.headers['X-Ratelimit-Remaining']}, Retry-After=${response.headers['Retry-After']}`);
    }
  }
}

export function setup() {
  // Limits are shared by source IP; let earlier requests expire before checking capacity.
  sleep(windowSeconds + 1);

  for (const endpoint of endpoints) {
    // Keep the fixed-window burst away from the minute boundary.
    const remainingMillis = 60000 - (Date.now() % 60000);
    if (endpoint === 'fixedwindow' && remainingMillis < 6000) {
      sleep(remainingMillis / 1000 + 0.1);
    }

    const started = Date.now();
    const responses = http.batch(Array.from({ length: limit * 2 }, () =>
      ['GET', `${baseUrl}/api/${endpoint}`, null, params(endpoint, 'verify')]
    ));
    check(responses, {
      'burst completes before a bucket can refill': () => Date.now() - started < 5000,
      'burst accepts exactly 10 requests': (rs) => rs.filter((r) => r.status === 200).length === limit,
      'burst rejects the next 10 requests': (rs) => rs.filter((r) => r.status === 429).length === limit,
    }, { endpoint, phase: 'verify' });
    for (const response of responses) validate(response, endpoint, 'verify');
  }

  sleep(windowSeconds + 1);
  for (const endpoint of endpoints) {
    const response = http.get(`${baseUrl}/api/${endpoint}`, params(endpoint, 'recovery'));
    check(response, { 'requests recover after the window': (r) => r.status === 200 },
      { endpoint, phase: 'recovery' });
    validate(response, endpoint, 'recovery');
  }
}

export default function () {
  for (const endpoint of endpoints) {
    validate(http.get(`${baseUrl}/api/${endpoint}`, params(endpoint, 'load')), endpoint, 'load');
  }
  sleep(0.1);
}
