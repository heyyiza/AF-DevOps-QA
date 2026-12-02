# ADR-002 — *Persist-before-publish* com reenvio automático

- **Status:** Aceita — 02/12/2026
- **Requisito:** RNF02 (continuar aceitando solicitações de treinamento com o ML indisponível)

## Contexto
O treinamento de modelos é feito pelo `ml-service` (Python) e pode demorar. O ML pode estar fora do ar (deploy, falha) e até o broker pode estar temporariamente indisponível. O usuário não pode receber erro por isso.

## Decisão
No `training-service`:
1. **Gravar** a solicitação no PostgreSQL (`PENDING`, `published=false`) — a solicitação passa a existir.
2. **Tentar publicar** `training.requested` no RabbitMQ. Se der certo, marcar `published=true`.
3. Se a publicação falhar, **não devolver erro**: responder `202 Accepted`. Um agendador (`RepublishScheduler`, a cada 10 s) reenvia as solicitações com `published=false`.
4. As filas são **duráveis** e declaradas pelo próprio `training-service`: se o ML estiver fora, as mensagens esperam na fila até ele voltar.
5. O `ml-service` dá *ack* só depois de concluir e é **idempotente** por `requestId`.

## Justificativa
Separa *aceitar* de *processar*. A aceitação depende apenas do banco do próprio serviço; o processamento depende do ML e é retomado sozinho. Cobre dois cenários de falha: ML fora (a fila retém) e broker fora (o reenvio retém).

## Consequências / trade-offs
- (+) Nenhuma solicitação aceita é perdida; o usuário vê o estado real ("Na fila").
- (−) Entrega *at-least-once*: pode haver mensagem duplicada (mitigada pela idempotência no consumidor).
- (−) Há uma janela (entre gravar e publicar) em que o estado é `published=false`; o reenvio cobre essa janela.
- (−) Alternativa mais robusta, mas mais complexa: *outbox* transacional com CDC (Debezium) — descartada pelo custo operacional (RNF05).
