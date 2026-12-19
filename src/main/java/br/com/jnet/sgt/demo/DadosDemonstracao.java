package br.com.jnet.sgt.demo;

import br.com.jnet.sgt.auth.Perfil;
import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.checklist.dominio.TipoFoto;
import br.com.jnet.sgt.checklist.dto.ChecklistResponse;
import br.com.jnet.sgt.checklist.dto.PreencherChecklistRequest;
import br.com.jnet.sgt.checklist.servico.ChecklistService;
import br.com.jnet.sgt.checklist.servico.FotoService;
import br.com.jnet.sgt.estoque.dominio.CategoriaItem;
import br.com.jnet.sgt.estoque.dominio.Unidade;
import br.com.jnet.sgt.estoque.dto.EntradaRequest;
import br.com.jnet.sgt.estoque.dto.ItemQuantidade;
import br.com.jnet.sgt.estoque.dto.TipoItemRequest;
import br.com.jnet.sgt.estoque.dto.TransferenciaTecnicoRequest;
import br.com.jnet.sgt.estoque.servico.MovimentacaoService;
import br.com.jnet.sgt.estoque.servico.TipoItemService;
import br.com.jnet.sgt.ordens.dominio.Periodo;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import br.com.jnet.sgt.ordens.dto.*;
import br.com.jnet.sgt.ordens.repositorio.ClienteRepository;
import br.com.jnet.sgt.ordens.servico.ClienteService;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import br.com.jnet.sgt.ordens.servico.TecnicoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Popula o sistema com dados fictícios para demonstração. Só roda com o perfil
 * "demo" e só se o banco ainda não tiver clientes. Todos os nomes são inventados.
 */
@Component
@Profile("demo")
@Order(100)
class DadosDemonstracao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemonstracao.class);
    private static final String SENHA_TECNICO = "tecnico123";

    private final ClienteRepository clientesRepo;
    private final UsuarioRepository usuarios;
    private final ClienteService clientes;
    private final TecnicoService tecnicos;
    private final OrdemServicoService ordens;
    private final TipoItemService tipos;
    private final MovimentacaoService estoque;
    private final ChecklistService checklists;
    private final FotoService fotos;

    DadosDemonstracao(ClienteRepository clientesRepo, UsuarioRepository usuarios, ClienteService clientes,
                      TecnicoService tecnicos, OrdemServicoService ordens, TipoItemService tipos,
                      MovimentacaoService estoque, ChecklistService checklists, FotoService fotos) {
        this.clientesRepo = clientesRepo;
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.ordens = ordens;
        this.tipos = tipos;
        this.estoque = estoque;
        this.checklists = checklists;
        this.fotos = fotos;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (clientesRepo.count() > 0) {
            return;
        }
        UsuarioAutenticado admin = new UsuarioAutenticado(
                usuarios.findAll().stream().filter(u -> u.getPerfil() == Perfil.ADMIN).findFirst().orElseThrow().getId(),
                Perfil.ADMIN);
        LocalDate hoje = LocalDate.now();

        // Técnicos
        long joao = tecnicos.criar(new NovoTecnicoRequest("João Lima", "(11) 98888-1001", "joao@jnet.local", SENHA_TECNICO)).id();
        long ana = tecnicos.criar(new NovoTecnicoRequest("Ana Reis", "(11) 98888-1002", "ana@jnet.local", SENHA_TECNICO)).id();
        long marcos = tecnicos.criar(new NovoTecnicoRequest("Marcos Teixeira", "(11) 98888-1003", "marcos@jnet.local", SENHA_TECNICO)).id();
        UsuarioAutenticado tJoao = tecnicoLogado("joao@jnet.local");
        UsuarioAutenticado tAna = tecnicoLogado("ana@jnet.local");

        // Clientes
        List<Long> c = List.of(
                cliente("Maria Souza", "Rua das Acácias, 120 - Centro", "600 Mega"),
                cliente("Pedro Almeida", "Av. Brasil, 1450 - Jardim América", "400 Mega"),
                cliente("Luciana Ferraz", "Rua Sete de Setembro, 88 - Vila Nova", "1 Giga"),
                cliente("Roberto Nunes", "Rua do Comércio, 301 - Centro", "300 Mega"),
                cliente("Carla Mendes", "Rua das Palmeiras, 45 - Parque Verde", "600 Mega"),
                cliente("Fernando Rocha", "Estrada Municipal, km 4 - Zona Rural", "200 Mega"),
                cliente("Patrícia Lopes", "Rua Santos Dumont, 512 - Aeroporto", "400 Mega"),
                cliente("Eduardo Pires", "Av. das Indústrias, 900 - Distrito", "1 Giga"));

        // Estoque
        long onu = tipos.criar(new TipoItemRequest("ONU GPON", CategoriaItem.EQUIPAMENTO, Unidade.UN, new BigDecimal("8"))).id();
        long roteador = tipos.criar(new TipoItemRequest("Roteador Wi-Fi 6", CategoriaItem.EQUIPAMENTO, Unidade.UN, new BigDecimal("4"))).id();
        long cabo = tipos.criar(new TipoItemRequest("Cabo drop", CategoriaItem.MATERIAL, Unidade.M, new BigDecimal("300"))).id();
        long conector = tipos.criar(new TipoItemRequest("Conector SC/APC", CategoriaItem.MATERIAL, Unidade.UN, new BigDecimal("50"))).id();
        long esticador = tipos.criar(new TipoItemRequest("Esticador", CategoriaItem.MATERIAL, Unidade.UN, new BigDecimal("30"))).id();

        estoque.entrada(new EntradaRequest(onu, series("ONU-DEMO-", 14), null, "NF 1021 - fornecedor fictício"), admin);
        estoque.entrada(new EntradaRequest(roteador, series("RTR-DEMO-", 7), null, "NF 1022"), admin);
        estoque.entrada(new EntradaRequest(cabo, List.of(), new BigDecimal("1000"), "Bobina 1 km"), admin);
        estoque.entrada(new EntradaRequest(conector, List.of(), new BigDecimal("200"), null), admin);
        estoque.entrada(new EntradaRequest(esticador, List.of(), new BigDecimal("40"), null), admin);

        estoque.saidaParaTecnico(new TransferenciaTecnicoRequest(joao, List.of("ONU-DEMO-01", "ONU-DEMO-02", "ONU-DEMO-03", "RTR-DEMO-01"),
                List.of(qtd(cabo, 250), qtd(conector, 30), qtd(esticador, 10)), "Kit semanal"), admin);
        estoque.saidaParaTecnico(new TransferenciaTecnicoRequest(ana, List.of("ONU-DEMO-04", "ONU-DEMO-05", "RTR-DEMO-02", "RTR-DEMO-03"),
                List.of(qtd(cabo, 250), qtd(conector, 30), qtd(esticador, 10)), "Kit semanal"), admin);
        estoque.saidaParaTecnico(new TransferenciaTecnicoRequest(marcos, List.of("ONU-DEMO-06"),
                List.of(qtd(cabo, 150), qtd(conector, 20)), null), admin);

        // Ordem concluída com sinal bom
        long os1 = abrir(c.get(0), TipoOrdem.INSTALACAO, "Instalação 600 Mega");
        executarEConcluir(os1, joao, hoje.minusDays(1), Periodo.MANHA, tJoao, admin, new BigDecimal("-19.8"),
                new BigDecimal("612"), "Maria Souza", List.of("ONU-DEMO-01"), List.of(qtd(cabo, 85), qtd(conector, 2), qtd(esticador, 2)));

        // Ordem concluída com sinal fora da faixa: gera alerta para o escritório
        long os2 = abrir(c.get(5), TipoOrdem.INSTALACAO, "Instalação em zona rural, rota longa");
        executarEConcluir(os2, ana, hoje.minusDays(1), Periodo.TARDE, tAna, admin, new BigDecimal("-28.6"),
                new BigDecimal("198"), "Fernando Rocha", List.of("ONU-DEMO-04"), List.of(qtd(cabo, 140), qtd(conector, 2), qtd(esticador, 3)));

        // Em andamento, com checklist pela metade
        long os3 = abrir(c.get(2), TipoOrdem.INSTALACAO, "Instalação 1 Giga com roteador Wi-Fi 6");
        ordens.atribuir(os3, new AtribuirOrdemRequest(joao, hoje, Periodo.MANHA), admin);
        ordens.alterarStatus(os3, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, "Cheguei no cliente"), tJoao);
        ChecklistResponse ck = checklists.visualizar(os3, tJoao);
        checklists.preencher(os3, new PreencherChecklistRequest(
                ck.itens().stream().limit(2).map(ChecklistResponse.Item::itemId).toList(),
                new BigDecimal("-21.4"), null, null), tJoao);
        fotos.enviar(os3, TipoFoto.CTO, imagem("CTO 14 - porta 6", new Color(30, 90, 160)), tJoao);

        // Agenda de hoje e de amanhã
        agendar(abrir(c.get(1), TipoOrdem.MANUTENCAO, "Cliente relata quedas à noite"), joao, hoje, Periodo.TARDE, admin);
        agendar(abrir(c.get(3), TipoOrdem.TROCA_EQUIPAMENTO, "Trocar roteador antigo por Wi-Fi 6"), ana, hoje, Periodo.MANHA, admin);
        agendar(abrir(c.get(4), TipoOrdem.MUDANCA_ENDERECO, "Mudança para Rua das Palmeiras, 47"), marcos, hoje, Periodo.MANHA, admin);
        agendar(abrir(c.get(6), TipoOrdem.INSTALACAO, "Instalação 400 Mega"), marcos, hoje.plusDays(1), Periodo.TARDE, admin);

        // Abertas, aguardando distribuição
        abrir(c.get(7), TipoOrdem.INSTALACAO, "Instalação empresarial 1 Giga");
        abrir(c.get(2), TipoOrdem.MANUTENCAO, "Sinal oscilando em dias de chuva");

        // Cancelada
        long os4 = abrir(c.get(3), TipoOrdem.RETIRADA, "Retirada por cancelamento de contrato");
        ordens.cancelar(os4, new CancelarOrdemRequest("Cliente desistiu do cancelamento e renovou o plano"), admin);

        log.info("Dados de demonstração criados. Técnicos: joao@, ana@, marcos@jnet.local (senha {})", SENHA_TECNICO);
    }

    private void executarEConcluir(long ordem, long tecnico, LocalDate data, Periodo periodo, UsuarioAutenticado quem,
                                   UsuarioAutenticado admin, BigDecimal sinal, BigDecimal velocidade, String nomeCliente,
                                   List<String> instalados, List<ItemQuantidade> materiais) {
        ordens.atribuir(ordem, new AtribuirOrdemRequest(tecnico, data, periodo), admin);
        ordens.alterarStatus(ordem, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, null), quem);
        ChecklistResponse ck = checklists.visualizar(ordem, quem);
        checklists.preencher(ordem, new PreencherChecklistRequest(
                ck.itens().stream().map(ChecklistResponse.Item::itemId).toList(), sinal, velocidade, nomeCliente), quem);
        fotos.enviar(ordem, TipoFoto.CTO, imagem("CTO - caixa fechada", new Color(30, 90, 160)), quem);
        fotos.enviar(ordem, TipoFoto.PONTO_TERMINACAO, imagem("Ponto de terminação", new Color(20, 130, 90)), quem);
        fotos.enviar(ordem, TipoFoto.EQUIPAMENTO, imagem("ONU instalada", new Color(150, 70, 30)), quem);
        ordens.alterarStatus(ordem, new AlterarStatusRequest(StatusOrdem.CONCLUIDA, "Serviço finalizado", instalados,
                List.of(), materiais.stream().map(m -> new MaterialUsado(m.tipoItemId(), m.quantidade())).toList()), quem);
    }

    private long cliente(String nome, String endereco, String plano) {
        return clientes.criar(new ClienteRequest(nome, endereco, "(11) 97777-" + (1000 + nome.length() * 37), plano)).id();
    }

    private long abrir(long cliente, TipoOrdem tipo, String descricao) {
        return ordens.abrir(new AbrirOrdemRequest(cliente, tipo, descricao), adminLogado()).id();
    }

    private void agendar(long ordem, long tecnico, LocalDate data, Periodo periodo, UsuarioAutenticado admin) {
        ordens.atribuir(ordem, new AtribuirOrdemRequest(tecnico, data, periodo), admin);
    }

    private UsuarioAutenticado adminLogado() {
        return new UsuarioAutenticado(usuarios.findAll().stream()
                .filter(u -> u.getPerfil() == Perfil.ADMIN).findFirst().orElseThrow().getId(), Perfil.ADMIN);
    }

    private UsuarioAutenticado tecnicoLogado(String email) {
        return new UsuarioAutenticado(usuarios.findByEmailIgnoreCase(email).orElseThrow().getId(), Perfil.TECNICO);
    }

    private static ItemQuantidade qtd(long tipo, int quantidade) {
        return new ItemQuantidade(tipo, BigDecimal.valueOf(quantidade));
    }

    private static List<String> series(String prefixo, int quantidade) {
        return IntStream.rangeClosed(1, quantidade).mapToObj(i -> prefixo + String.format("%02d", i)).toList();
    }

    /** Imagem gerada para ilustrar as fotos (não é foto real). */
    private static byte[] imagem(String legenda, Color cor) {
        BufferedImage img = new BufferedImage(1280, 960, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, cor, 1280, 960, cor.darker().darker()));
        g.fillRect(0, 0, 1280, 960);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 64));
        g.drawString(legenda, 80, 460);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 36));
        g.drawString("Imagem de demonstração - SGT J.NET", 80, 540);
        g.dispose();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
