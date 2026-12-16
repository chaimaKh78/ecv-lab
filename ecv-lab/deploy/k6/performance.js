import http from 'k6/http';
import { check, sleep } from 'k6';

// the frontend (its nginx forwards /auth and /api to the api-gateway).
const BASE_URL = __ENV.BASE_URL || 'http://192.168.56.200';
const JSON_HEADERS = { 'Content-Type': 'application/json' };

// ② load profile from the guide: ramp up to 2 iterations/second, hold 3 min, ramp down
export const options = {
    setupTimeout: '4m',                                 // setup() may wait for the app after a deploy
  tags: { app_version: __ENV.APP_VERSION || 'local' }, // the "name on the exam paper"
  thresholds: {
    'http_req_duration{scenario:load_test}': ['p(95)<3000'],
    'http_req_failed{scenario:load_test}': ['rate<0.01'],
  },
  scenarios: {
    load_test: {
      executor: 'ramping-arrival-rate',
      startRate: 0,
      timeUnit: '1s',
      preAllocatedVUs: 10,
      maxVUs: 50,
      stages: [
        { target: 1, duration: '15s' }, // warm-up
        { target: 2, duration: '15s' }, // reach target load
        { target: 2, duration: '3m' },  // sustain
        { target: 0, duration: '30s' }, // ramp down
      ],
    },
  },
};

// ③ runs ONCE before the test: create 2 users (Alice sends messages to Bob)
export function setup() {
  // right after a deploy the pods are Ready, but the gateway may need ~1 min to find
  // the services in Eureka -> try again instead of failing at the first try
  for (let i = 1; i <= 12; i++) {
    const suffix = `${Date.now()}_${i}`; // new names each try
    const register = (name, display) =>
      http.post(`${BASE_URL}/auth/register`,
        JSON.stringify({ username: `${name}_${suffix}`, password: 'secret123', displayName: display }),
        { headers: JSON_HEADERS, timeout: '10s', tags: { name: 'Setup register' } });
    const a = register('k6_alice', 'k6 Alice');
    const b = register('k6_bob', 'k6 Bob');
    if (a.status === 201 && b.status === 201) {
      return { aliceName: a.json('username'), bobId: b.json('userId') };
    }
    console.warn(`setup try ${i}/12: register returned ${a.status} / ${b.status}, retrying in 5 s`);
    sleep(5);
  }
  throw new Error('setup failed: the app did not accept registrations for ~3 min');
}

// ④ one user journey, repeated for the whole test
export default function (data) {
  // 1. login
  const login = http.post(`${BASE_URL}/auth/login`,
    JSON.stringify({ username: data.aliceName, password: 'secret123' }),
    { headers: JSON_HEADERS, tags: { name: 'Login' } });
  check(login, { 'Login 200': (r) => r.status === 200 });
  if (login.status !== 200) return; // no token -> the next steps would only produce 401s

  const token = login.json('token');
  const me = login.json('userId');
  const auth = { headers: { ...JSON_HEADERS, Authorization: `Bearer ${token}` } };

  // 2. list posts
  const posts = http.get(`${BASE_URL}/api/posts`, { ...auth, tags: { name: 'List posts' } });
  check(posts, { 'List posts 200': (r) => r.status === 200 });

  // 3. create a post
  const post = http.post(`${BASE_URL}/api/posts`,
    JSON.stringify({ content: `k6 post at ${new Date().toISOString()}` }),
    { ...auth, tags: { name: 'Create post' } });
  check(post, { 'Create post 201': (r) => r.status === 201 });

  // 4. view my profile (the gateway aggregates user-service + post-service)
  const profile = http.get(`${BASE_URL}/api/profile/${me}`, { ...auth, tags: { name: 'Profile' } });
  check(profile, { 'Profile 200': (r) => r.status === 200 });

  // 5. send a message to Bob
  const msg = http.post(`${BASE_URL}/api/messages`,
    JSON.stringify({ toUserId: data.bobId, content: 'hello from k6' }),
    { ...auth, tags: { name: 'Send message' } });
  check(msg, { 'Send message 201': (r) => r.status === 201 });

  // 6. read my inbox
  const inbox = http.get(`${BASE_URL}/api/messages/inbox`, { ...auth, tags: { name: 'Inbox' } });
  check(inbox, { 'Inbox 200': (r) => r.status === 200 });

  sleep(1); // think time: a real user pauses between actions
}
