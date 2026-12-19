# Especificação do SGT J.NET

## Tecnologias

A stack cobre exatamente as palavras-chave que faltam no currículo para vagas Java júnior.

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 3 (Spring Web, Spring Data JPA, Spring Security, Bean Validation) |
| Persistência | Hibernate, PostgreSQL, Flyway (versionamento do banco) |
| Autenticação | Spring Security com JWT; perfis Administrador e Técnico |
| Documentação da API | OpenAPI (Swagger UI) |
| Testes | JUnit 5, Mockito, Testcontainers |
| Build | Maven |
| Telas do sistema | Thymeleaf + HTMX, responsivo para celular (mantém o projeto centrado em Java) |
| Landing page | HTML, CSS (Tailwind) e JavaScript, publicada à parte |
| Infraestrutura | Docker, Docker Compose, GitHub Actions (CI) |
| Fotos do checklist | Armazenamento compatível com S3 (MinIO no Docker) |

**Arquitetura:** um único back-end (monólito modular), com um pacote por módulo (ordens, estoque, checklist) e camadas controller, service e repository. É simples de implantar e fácil de explicar em entrevista.

## Módulo 1: Ordens de serviço e agenda dos técnicos

O escritório abre e distribui as ordens; cada técnico vê no celular a própria agenda do dia.

### Funcionalidades da primeira versão

- Cadastro de clientes (nome, endereço, telefone, plano) e de técnicos.
- Abertura de ordem de serviço com tipo: instalação, manutenção, troca de equipamento, mudança de endereço, retirada.
- Atribuição a um técnico com data e período (manhã ou tarde).
- Status da ordem: Aberta, Agendada, Em andamento, Concluída, Cancelada, com registro de quem mudou e quando.
- Agenda do dia por técnico e visão geral para o escritório.
- Histórico de ordens por cliente.
- Filtros por status, técnico, tipo e período.

### Regras de negócio

- Só o administrador cria, atribui e cancela ordens; o técnico só altera o status das próprias ordens.
- Uma ordem concluída não pode voltar a Aberta; reabrir gera uma nova ordem ligada à anterior.
- Cancelamento exige motivo.

**Entidades principais:** Cliente, Tecnico, OrdemServico, HistoricoStatus.

## Módulo 2: Estoque de equipamentos

Cada ONU e roteador é rastreado pelo número de série: no almoxarifado, com qual técnico ou instalado em qual cliente.

### Funcionalidades da primeira versão

- Cadastro de tipos de item: equipamentos com número de série (ONU, roteador) e materiais por quantidade (cabo drop em metros, conectores, esticadores).
- Entrada de estoque (compra ou devolução).
- Saída para técnico: o técnico passa a ser responsável pelo item.
- Baixa automática ao concluir a ordem de serviço: o equipamento fica vinculado ao cliente.
- Retirada: equipamento volta do cliente para o estoque, com estado (funcionando ou com defeito).
- Saldo por item, estoque com cada técnico e alerta de estoque mínimo.

### Regras de negócio

- Toda movimentação gera um registro imutável (quem, quando, de onde, para onde); o saldo é calculado a partir das movimentações.
- Um número de série só pode estar em um lugar por vez.
- Saldo nunca fica negativo; a operação é recusada com mensagem clara.
- Duas saídas simultâneas do mesmo item não podem passar (controle de concorrência com versionamento otimista do JPA).

**Entidades principais:** TipoItem, Equipamento, Movimentacao, SaldoMaterial.

## Módulo 3: Checklist de instalação pelo celular

Ao concluir uma ordem, o técnico preenche um checklist no celular e o escritório vê o resultado na hora, sem foto perdida no WhatsApp.

### Funcionalidades da primeira versão

- Checklist por tipo de ordem (instalação tem itens diferentes de manutenção), configurável pelo administrador.
- Itens marcáveis, como: fibra fusionada, caixa fechada, roteador configurado, teste de velocidade feito, cliente orientado.
- Registro do sinal óptico medido (dBm) e da velocidade testada.
- Materiais usados, que dão baixa automática no estoque do técnico (integra com o Módulo 2).
- Fotos: CTO, ponto de terminação e equipamento instalado.
- Assinatura ou nome do cliente confirmando o atendimento.

### Regras de negócio

- A ordem só pode ser concluída com o checklist completo e pelo menos uma foto.
- Sinal óptico fora da faixa aceitável gera alerta para o escritório (a faixa é configurável pela empresa).
- Fotos são comprimidas no envio e guardadas fora do banco de dados.

**Entidades principais:** ModeloChecklist, ItemChecklist, ChecklistPreenchido, Foto.

## Landing page do sistema

Uma página de apresentação do produto, com visual de empresa de software. Serve como vitrine no currículo e no LinkedIn, e como porta de entrada se o sistema for oferecido a outros provedores da região.

### Seções

1. Abertura: frase de impacto sobre o problema (por exemplo, "Sua equipe técnica organizada, do chamado à instalação"), botão de chamada e imagem do painel.
2. O problema: ordens no caderno, estoque que some, fotos perdidas no WhatsApp.
3. Os três módulos: um bloco para cada, com ícone, descrição curta e captura de tela.
4. Como funciona: três passos (o escritório abre a ordem, o técnico executa e registra, o gestor acompanha).
5. Resultados: números reais do piloto na J.NET, quando houver (ordens registradas, tempo economizado). Sem números inventados.
6. Contato: formulário ou botão de WhatsApp.
7. Rodapé: links, GitHub e créditos.

### Padrão de qualidade

- Responsiva, com foco no celular.
- Nota acima de 90 no Lighthouse (desempenho, acessibilidade, SEO).
- Animações leves ao rolar a página, sem pesar no carregamento.
- Publicada gratuitamente (GitHub Pages, Vercel ou Netlify) com link no currículo.
- Capturas de tela com dados fictícios.

## Fora do escopo da primeira versão

Estes itens ficam para depois, para a primeira versão ficar pronta em cerca de 10 semanas:

- Aplicativo nativo Android ou iOS (a versão web responsiva atende o técnico).
- Funcionamento offline em áreas sem sinal.
- Integração com sistemas de gestão de provedor (IXC, MK Solutions) e com OLTs.
- Financeiro, cobrança e notas fiscais.
- Mapa e rotas dos técnicos.
- Uso por vários provedores no mesmo sistema (multi-tenant): só se a ideia de vender para outros provedores avançar.
