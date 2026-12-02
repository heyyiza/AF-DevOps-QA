// RNF01 - 95% das classificacoes em ate 2 s com 300 usuarios simultaneos.
//
// Execucao (com a aplicacao no ar via `docker compose up --build`):
//   docker run --rm -i --network host grafana/k6 run - < loadtest/classificar.js
// (no Docker Desktop/Windows/Mac troque --network host por: -e BASE_URL=http://host.docker.internal:8080)
//
// O teste passa pelo GATEWAY (caminho real do usuario): /api/ml/classificar -> ml-service.
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  stages: [
    { duration: '20s', target: 300 },  // sobe ate 300 usuarios simultaneos
    { duration: '60s', target: 300 },  // mantem a carga
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<2000'],  // RNF01
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

export default function () {
  const payload = JSON.stringify({
    nota_media: Math.random() * 10,
    horas_estudo_mes: Math.random() * 60,
    anos_experiencia: Math.random() * 15,
  });
  const res = http.post(`${BASE_URL}/api/ml/classificar`, payload, {
    headers: { 'Content-Type': 'application/json' },
  });
  check(res, {
    'status 200': (r) => r.status === 200,
    'tem nivel': (r) => r.status === 200 && !!r.json('nivel'),
  });
  sleep(Math.random() * 0.5 + 0.1);  // "tempo de pensar" do usuario
}
