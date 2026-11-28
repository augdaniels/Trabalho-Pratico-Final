import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.Consumer;

public class Menu {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final BigDecimal VALOR_LAVAGEM = new BigDecimal("65.00");

    // Um único Scanner para o programa inteiro
    private final Scanner scanner = new Scanner(System.in);
    private final List<Agendamento> agendamentos = new ArrayList<>();
    private final List<Pagamento> pagamentos = new ArrayList<>();

    public void executar() {
        int opcao;

        do {
            exibirMenu();
            opcao = lerInteiro("Escolha uma opção: ");
            System.out.println();

            switch (opcao) {
                case 1 -> registrarServico();
                case 2 -> listarAgendamentos();
                case 3 -> comAgendamento("registrar o pagamento", this::pagar);
                case 4 -> comAgendamento("concluir o agendamento", this::concluir);
                case 5 -> comAgendamento("cancelar o agendamento", this::cancelar);
                case 6 -> comAgendamento("atualizar a data", this::atualizarData);
                case 0 -> System.out.println("Encerrando o sistema. Até logo!");
                default -> System.out.println("Opção inválida.");
            }
            System.out.println();
        } while (opcao != 0);

        scanner.close();
    }

    private void exibirMenu() {
        System.out.println("===== LAVA-RÁPIDO =====");
        System.out.println("1 - Registrar serviço (novo agendamento)");
        System.out.println("2 - Serviços agendados");
        System.out.println("3 - Registrar pagamento");
        System.out.println("4 - Concluir agendamento");
        System.out.println("5 - Cancelar agendamento (exclui)");
        System.out.println("6 - Atualizar data do agendamento");
        System.out.println("0 - Sair");
    }

    // ---------- Opção 1 e 2 ----------

    private void registrarServico() {
        System.out.println("=== Cliente ===");
        Cliente cliente = new Cliente(lerTexto("Nome: "), lerTexto("Telefone: "));

        System.out.println();
        System.out.println("=== Veículo ===");
        Veiculo veiculo = new Veiculo(lerTexto("Placa: "), lerTexto("Modelo: "), cliente);

        System.out.println();
        System.out.println("=== Funcionário ===");
        Funcionario funcionario = new Funcionario(lerTexto("Nome: "), lerTexto("Cargo: "));

        System.out.println();
        System.out.println("=== Agendamento ===");
        LocalDateTime dataHora = lerDataHora("Data e hora (dd/MM/yyyy HH:mm): ");
        Agendamento agendamento = new Agendamento(dataHora, cliente, veiculo, funcionario);

        System.out.println();
        System.out.println("=== Serviços (valor fixo: " + dinheiro(VALOR_LAVAGEM) + ") ===");
        do {
            Servico servico = new Servico(lerTexto("Nome do serviço: "), VALOR_LAVAGEM);
            Servico.cadastrar(servico);
            agendamento.adicionarServico(servico);
        } while (lerSimNao("Adicionar outro serviço? (s/n): "));

        agendamentos.add(agendamento);
        System.out.println();
        System.out.println("Agendamento #" + agendamento.getIdAgendamento()
                + " registrado. Total: " + dinheiro(agendamento.calcularTotal()));
    }

    private void listarAgendamentos() {
        if (agendamentos.isEmpty()) {
            System.out.println("Nenhum agendamento registrado.");
            return;
        }
        System.out.println("=== Serviços agendados ===");
        for (Agendamento agendamento : agendamentos) {
            Pagamento pago = pagamentoPago(agendamento);
            System.out.println("Agendamento #" + agendamento.getIdAgendamento()
                    + " | " + agendamento.getDataHora().format(FORMATO)
                    + " | " + agendamento.getStatus());
            System.out.println("  Cliente: " + agendamento.getCliente().getNome()
                    + " | Veículo: " + agendamento.getVeiculo().getModelo()
                    + " (" + agendamento.getVeiculo().getPlaca() + ")"
                    + " | Funcionário: " + agendamento.getFuncionario().getNome());
            for (Servico servico : agendamento.getServicos()) {
                System.out.println("  - " + servico.getNome() + ": " + dinheiro(servico.getValor()));
            }
            System.out.println("  Total: " + dinheiro(agendamento.calcularTotal())
                    + " | Pagamento: " + (pago == null ? "não pago" : "PAGO (" + pago.getTipoPagamento() + ")"));
        }
    }

    // ---------- Opções 3 a 6 (cada uma recebe o agendamento já escolhido) ----------

    private void pagar(Agendamento agendamento) {
        if (pagamentoPago(agendamento) != null) {
            throw new IllegalStateException("Este agendamento já foi pago.");
        }
        Pagamento pagamento = new Pagamento(agendamento);
        pagamento.registrarPagamento(scanner);
        pagamentos.add(pagamento);
    }

    private void concluir(Agendamento agendamento) {
        agendamento.concluir();
        System.out.println("Agendamento #" + agendamento.getIdAgendamento() + " concluído.");
    }

    private void cancelar(Agendamento agendamento) {
        if (pagamentoPago(agendamento) != null) {
            throw new IllegalStateException("Este agendamento já foi pago e não pode ser cancelado.");
        }
        agendamento.cancelar();
        agendamentos.remove(agendamento);
        System.out.println("Agendamento #" + agendamento.getIdAgendamento() + " cancelado e excluído.");
    }

    private void atualizarData(Agendamento agendamento) {
        if (agendamento.getStatus() != StatusAgendamento.AGENDADO) {
            throw new IllegalStateException(
                    "Só é possível alterar a data de um agendamento AGENDADO. Status atual: "
                            + agendamento.getStatus());
        }
        LocalDateTime novaData = lerDataHora("Nova data e hora (dd/MM/yyyy HH:mm): ");
        agendamento.setDataHora(novaData);
        System.out.println("Data do agendamento #" + agendamento.getIdAgendamento()
                + " atualizada para " + novaData.format(FORMATO) + ".");
    }

    // ---------- Apoio ----------

    // Escolhe o agendamento e executa a ação; qualquer regra violada vira uma mensagem
    private void comAgendamento(String acao, Consumer<Agendamento> operacao) {
        Agendamento agendamento = escolherAgendamento();
        if (agendamento == null) {
            return;
        }
        try {
            operacao.accept(agendamento);
        } catch (IllegalStateException | IllegalArgumentException e) {
            System.out.println("Não foi possível " + acao + ": " + e.getMessage());
        }
    }

    // Mostra a lista e pede o id; devolve null se não houver agendamento ou o id não existir
    private Agendamento escolherAgendamento() {
        if (agendamentos.isEmpty()) {
            System.out.println("Nenhum agendamento registrado.");
            return null;
        }
        listarAgendamentos();
        System.out.println();
        int id = lerInteiro("Id do agendamento: ");
        for (Agendamento agendamento : agendamentos) {
            if (agendamento.getIdAgendamento() == id) {
                return agendamento;
            }
        }
        System.out.println("Agendamento não encontrado.");
        return null;
    }

    // Devolve o pagamento PAGO desse agendamento, ou null se não houver
    private Pagamento pagamentoPago(Agendamento agendamento) {
        for (Pagamento pagamento : pagamentos) {
            if (pagamento.getAgendamento() == agendamento
                    && pagamento.getStatusPagamento() == StatusPagamento.PAGO) {
                return pagamento;
            }
        }
        return null;
    }

    // Mostra o valor sempre com 2 casas (ex.: R$ 65.00)
    private static String dinheiro(BigDecimal valor) {
        return "R$ " + valor.setScale(2, RoundingMode.HALF_UP);
    }

    // Repete a pergunta até o usuário digitar algo (não aceita vazio)
    private String lerTexto(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String entrada = scanner.nextLine().trim();
            if (!entrada.isEmpty()) {
                return entrada;
            }
            System.out.println("O campo não pode ficar vazio.");
        }
    }

    // Repete até o usuário digitar um número inteiro
    private int lerInteiro(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String entrada = scanner.nextLine().trim();
            try {
                return Integer.parseInt(entrada);
            } catch (NumberFormatException e) {
                System.out.println("Digite um número inteiro.");
            }
        }
    }

    // Repete até a data e a hora estarem no formato dd/MM/yyyy HH:mm
    private LocalDateTime lerDataHora(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String entrada = scanner.nextLine().trim();
            try {
                return LocalDateTime.parse(entrada, FORMATO);
            } catch (DateTimeParseException e) {
                System.out.println("Data inválida. Use o formato dd/MM/yyyy HH:mm (ex.: 01/12/2026 09:00).");
            }
        }
    }

    // Repete até o usuário digitar s ou n
    private boolean lerSimNao(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String entrada = scanner.nextLine().trim().toLowerCase();
            if (entrada.equals("s")) {
                return true;
            }
            if (entrada.equals("n")) {
                return false;
            }
            System.out.println("Digite s para sim ou n para não.");
        }
    }
}