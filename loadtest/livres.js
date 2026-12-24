// Exercice 9 : test de charge k6 sur GET /api/livres
// 100 requêtes par seconde pendant 30 s, puis latences p50 (med) / p95 / p99.
// Lancer (Tomcat démarré) : k6 run loadtest\livres.js
import http from 'k6/http';
import { check } from 'k6';

const BASE = 'http://localhost:8080/bibliotech/api';

export const options = {
  scenarios: {
    lecture_catalogue: {
      executor: 'constant-arrival-rate',   // débit CONSTANT, quel que soit le temps de réponse
      rate: 100,                           // 100 requêtes...
      timeUnit: '1s',                      // ...par seconde
      duration: '30s',
      preAllocatedVUs: 20,                 // utilisateurs virtuels prêts au départ
      maxVUs: 100,                         // jusqu'à 100 si le serveur ralentit
    },
  },
  // statistiques affichées : med = p50
  summaryTrendStats: ['avg', 'min', 'med', 'p(95)', 'p(99)', 'max'],
  // objectifs : moins de 1 % d'erreurs, 95 % des requêtes en moins de 500 ms
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

// Exécuté UNE fois avant le test : on se connecte pour obtenir un token
export function setup() {
  const res = http.post(`${BASE}/login`,
    JSON.stringify({ login: 'alice', password: 'secret' }),
    { headers: { 'Content-Type': 'application/json' } });
  check(res, { 'login 200': (r) => r.status === 200 });
  return { token: res.json('token') };
}

// Exécuté 100 fois par seconde
export default function (data) {
  const res = http.get(`${BASE}/livres`, {
    headers: { Authorization: `Bearer ${data.token}` },
  });
  check(res, { 'statut 200': (r) => r.status === 200 });
}