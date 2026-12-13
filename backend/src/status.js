// Status padrão da OS e transições permitidas (mesmo modelo do Avyrenza desktop).
export const STATUSES = [
  { code: 'RECEBIDO', name: 'Recebido', group: 'entrada', final: false, next: ['EM_DIAGNOSTICO', 'CANCELADO'] },
  { code: 'EM_DIAGNOSTICO', name: 'Em diagnóstico', group: 'diagnostico', final: false, next: ['AG_APROVACAO', 'EM_MANUTENCAO', 'CANCELADO'] },
  { code: 'AG_APROVACAO', name: 'Aguardando aprovação', group: 'aprovacao', final: false, next: ['APROVADO', 'RECUSADO', 'CANCELADO'] },
  { code: 'APROVADO', name: 'Orçamento aprovado', group: 'aprovacao', final: false, next: ['AG_PECAS', 'EM_MANUTENCAO'] },
  { code: 'RECUSADO', name: 'Orçamento recusado', group: 'aprovacao', final: false, next: ['PRONTO_RETIRADA', 'AG_APROVACAO', 'CANCELADO'] },
  { code: 'AG_PECAS', name: 'Aguardando peças', group: 'execucao', final: false, next: ['EM_MANUTENCAO', 'CANCELADO'] },
  { code: 'EM_MANUTENCAO', name: 'Em manutenção', group: 'execucao', final: false, next: ['EM_TESTES', 'AG_PECAS', 'AG_APROVACAO'] },
  { code: 'EM_TESTES', name: 'Em testes', group: 'execucao', final: false, next: ['PRONTO_RETIRADA', 'EM_MANUTENCAO'] },
  { code: 'PRONTO_RETIRADA', name: 'Pronto para retirada', group: 'saida', final: false, next: ['ENTREGUE'] },
  { code: 'ENTREGUE', name: 'Entregue', group: 'encerrado', final: true, next: [] },
  { code: 'CANCELADO', name: 'Cancelado', group: 'encerrado', final: true, next: [] },
];

export const PRIORIDADES = ['BAIXA', 'NORMAL', 'ALTA', 'URGENTE'];

export function statusDef(code) {
  return STATUSES.find((s) => s.code === code);
}

export function canTransition(from, to) {
  const def = statusDef(from);
  return !!def && from !== to && def.next.includes(to);
}
