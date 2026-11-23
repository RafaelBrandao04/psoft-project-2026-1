package pt.psoft.g1.psoftg1.lendingmanagement.policies;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import pt.psoft.g1.psoftg1.bookmanagement.model.Book;
import pt.psoft.g1.psoftg1.configuration.LendingPolicyProperties;
import pt.psoft.g1.psoftg1.exceptions.LendingForbiddenException;
import pt.psoft.g1.psoftg1.lendingmanagement.model.Lending;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Testes Unitários Funcionais de Caixa-Opaca para {@link StandardLendingPolicy} (Critério C2.1 / C3.1).
 *
 * <p><b>SUT (System Under Test):</b> {@link StandardLendingPolicy}.
 * <p><b>Técnicas aplicadas:</b> Partição de Equivalência e Análise de Valores Limite (BVA) em total
 * isolamento através de Duplos de Teste Mockito (sem instanciar entidades reais de domínio):
 * <ul>
 *   <li><b>Dummies</b> para {@link Book} e {@link ReaderDetails} (apenas satisfazem a assinatura dos métodos).</li>
 *   <li><b>Stubs</b> para {@link Lending} (simulam apenas os retornos de atraso, renovações e devolução).</li>
 * </ul>
 *
 * <p>Cobertura das regras da especificação:
 * <ul>
 *   <li>2.1. Fronteiras de {@code MaxActiveLendings} (M-1 permitido; M e M+1 proibidos)</li>
 *   <li>2.2. {@code LendingPeriod} (&gt; 0 dias)</li>
 *   <li>2.3. {@code MaxRenewals} (&gt;= 0) e {@code RenewalPeriod} (&gt; 0 dias)</li>
 *   <li>2.4. Bloqueio de novo empréstimo quando o leitor tem algum empréstimo em atraso</li>
 *   <li>2.5. Bloqueio de renovação quando o empréstimo está em atraso ou já foi devolvido</li>
 *   <li>5.3. Validação de restrições dos parâmetros de configuração</li>
 * </ul>
 */
class StandardLendingPolicyTest {

    private StandardLendingPolicy policy;
    private LendingPolicyProperties properties;
    private ReaderDetails readerDetails;
    private Book book;

    @BeforeEach
    void setUp() {
        // Configuração controlada de base (não depende de ficheiros externos nem de BD):
        // Máx. 3 empréstimos ativos, duração de 15 dias, máx. 2 renovações de 15 dias cada
        properties = new LendingPolicyProperties();
        properties.getStandard().setMaxSimultaneousLendings(3);
        properties.getStandard().setDurationInDays(15);
        properties.getStandard().setMaxRenewals(2);
        properties.getStandard().setRenewalPeriodInDays(15);
        policy = new StandardLendingPolicy(properties);

        // DUMMIES (Duplos de Teste):
        // O SUT (StandardLendingPolicy) nunca lê atributos nem invoca métodos em Book ou ReaderDetails.
        // Usar Mockito.mock(...) evita instanciar Book/Author/Genre/Reader reais e impede que falhas
        // nos construtores dessas classes contaminem o teste unitário da política.
        book = Mockito.mock(Book.class);
        readerDetails = Mockito.mock(ReaderDetails.class);
    }

    // STUB de Lending apenas com dias de atraso (usado em validateCanLend)
    // É um Stub (e não Mock comportamental) porque só devolve valores configurados, sem verify().
    private Lending createLendingStub(int daysDelayed) {
        Lending lending = Mockito.mock(Lending.class);
        when(lending.getDaysDelayed()).thenReturn(daysDelayed);
        return lending;
    }

    // STUB de Lending para testes de renovação (validateCanRenew):
    // Simula exclusivamente atraso, contagem de renovações e data de devolução sem acoplar à classe real.
    private Lending createLendingStub(int daysDelayed, int renewalCount, LocalDate returnedDate) {
        Lending lending = createLendingStub(daysDelayed);
        when(lending.getRenewalCount()).thenReturn(renewalCount);
        when(lending.getReturnedDate()).thenReturn(returnedDate);
        return lending;
    }

    @Test
    @DisplayName("Standard policy is always applicable by default (Section 4.1)")
    void testIsApplicableAlwaysTrue() {
        // Secção 4.1: A política padrão aplica-se sempre (mesmo com argumentos nulos ou listas vazias)
        assertTrue(policy.isApplicable(readerDetails, book));
        assertTrue(policy.isApplicable(null, null));
        assertTrue(policy.isApplicable(readerDetails, book, List.of()));
        assertTrue(policy.isApplicable(readerDetails, book, List.of(), List.of()));
    }

    @Test
    @DisplayName("Standard policy returns expected parameters (Section 2.1 - 2.3)")
    void testPolicyDefaults() {
        // Verifica que os getters devolvem exatamente os valores carregados no setUp() e valores por omissão
        assertEquals("STANDARD", policy.getPolicyName());
        assertEquals(15, policy.getLendingDurationInDays());
        assertEquals(15, policy.getLendingDurationInDays(List.of()));
        assertEquals(3, policy.getMaxSimultaneousLendings());
        assertEquals(3, policy.getMaxActiveLendings());
        assertEquals(2, policy.getMaxRenewals());
        assertEquals(15, policy.getRenewalPeriodInDays());
        assertEquals(200, policy.getFineValuePerDayInCents());
        assertEquals(10, policy.getPriority());
    }

    @Test
    @DisplayName("Runtime update of duration, max books, renewals and fine takes effect immediately")
    void testRuntimeParameterUpdates() {
        // Verifica a atualização dinâmica dos parâmetros em tempo de execução via setters
        policy.setLendingDurationInDays(21);
        policy.setMaxSimultaneousLendings(5);
        policy.setMaxRenewals(3);
        policy.setRenewalPeriodInDays(10);
        policy.setFineValuePerDayInCents(250);
        policy.setPriority(12);

        assertEquals(21, policy.getLendingDurationInDays());
        assertEquals(5, policy.getMaxSimultaneousLendings());
        assertEquals(3, policy.getMaxRenewals());
        assertEquals(10, policy.getRenewalPeriodInDays());
        assertEquals(250, policy.getFineValuePerDayInCents());
        assertEquals(12, policy.getPriority());
    }

    @Test
    @DisplayName("Section 2.1 BVA Below Limit: Validation succeeds when reader has 0, 1, or MaxActiveLendings - 1 active lendings")
    void testValidateCanLendBoundaryBelowLimit() {
        // Partição válida (abaixo do limite M = 3): lista nula, 0, 1 e 2 (M - 1) empréstimos ativos em dia
        assertDoesNotThrow(() -> policy.validateCanLend(readerDetails, book, null));
        assertDoesNotThrow(() -> policy.validateCanLend(readerDetails, book, List.of()));

        Lending l1 = createLendingStub(0); // 0 dias de atraso (em dia)
        assertDoesNotThrow(() -> policy.validateCanLend(readerDetails, book, List.of(l1)));

        Lending l2 = createLendingStub(0); // 2 empréstimos ativos (fronteira M - 1 = 2) -> permitido
        assertDoesNotThrow(() -> policy.validateCanLend(readerDetails, book, List.of(l1, l2)));
    }

    @Test
    @DisplayName("Section 2.1 BVA At and Above Limit: Validation throws LendingForbiddenException at MaxActiveLendings and MaxActiveLendings + 1")
    void testValidateCanLendBoundaryAtAndAboveLimit() {
        // Partição inválida (na fronteira M = 3 e acima M + 1 = 4): deve bloquear com LendingForbiddenException
        Lending l1 = createLendingStub(0);
        Lending l2 = createLendingStub(0);
        Lending l3 = createLendingStub(0);

        // Fronteira exata: 3 empréstimos ativos (M = 3) -> proibido iniciar mais um
        assertThrows(LendingForbiddenException.class,
                () -> policy.validateCanLend(readerDetails, book, List.of(l1, l2, l3)));

        // Acima da fronteira: 4 empréstimos ativos (M + 1 = 4) -> proibido
        Lending l4 = createLendingStub(0);
        assertThrows(LendingForbiddenException.class,
                () -> policy.validateCanLend(readerDetails, book, List.of(l1, l2, l3, l4)));
    }

    @Test
    @DisplayName("Section 2.4: Reader with any overdue lending cannot start a new lending")
    void testValidateCanLendWithOverdueLending() {
        // BVA no atraso: 0 dias é permitido (acima), 1 dia de atraso (fronteira mínima > 0) já bloqueia
        Lending overdue = createLendingStub(1);

        assertThrows(LendingForbiddenException.class,
                () -> policy.validateCanLend(readerDetails, book, List.of(overdue)));
    }

    @Test
    @DisplayName("Section 2.3 BVA on MaxRenewals: Renewal allowed up to MaxRenewals - 1, forbidden at MaxRenewals")
    void testValidateCanRenewMaxRenewalsBoundaries() {
        // BVA no número de renovações (MaxRenewals = 2):
        // 0 renovações (< 2) -> permitido
        Lending zeroRenewals = createLendingStub(0, 0, null);
        assertDoesNotThrow(() -> policy.validateCanRenew(zeroRenewals, readerDetails, List.of(zeroRenewals)));

        // 1 renovação (fronteira MaxRenewals - 1 = 1) -> permitido
        Lending oneRenewal = createLendingStub(0, 1, null);
        assertDoesNotThrow(() -> policy.validateCanRenew(oneRenewal, readerDetails, List.of(oneRenewal)));

        // 2 renovações (fronteira exata MaxRenewals = 2) -> proibido renovar novamente
        Lending maxRenewalsReached = createLendingStub(0, 2, null);
        assertThrows(LendingForbiddenException.class,
                () -> policy.validateCanRenew(maxRenewalsReached, readerDetails, List.of(maxRenewalsReached)));
    }

    @Test
    @DisplayName("Section 2.3 BVA when MaxRenewals is 0: Zero renewals allowed")
    void testValidateCanRenewWhenMaxRenewalsIsZero() {
        // Caso extremo (fronteira inferior): se MaxRenewals = 0, nenhuma renovação é permitida
        StandardLendingPolicy zeroRenewalsPolicy = new StandardLendingPolicy(3, 15, 0, 15);
        Lending lending = createLendingStub(0, 0, null);

        assertThrows(LendingForbiddenException.class,
                () -> zeroRenewalsPolicy.validateCanRenew(lending, readerDetails, List.of(lending)));
    }

    @Test
    @DisplayName("Section 2.5: An overdue lending cannot be renewed")
    void testValidateCanRenewOverdueLendingForbidden() {
        // Secção 2.5: Um empréstimo com 5 dias de atraso não pode ser renovado
        Lending overdueLending = createLendingStub(5, 0, null);

        assertThrows(LendingForbiddenException.class,
                () -> policy.validateCanRenew(overdueLending, readerDetails, List.of(overdueLending)));

        // Também bloqueia se o próprio empréstimo estiver em dia mas o leitor tiver outro em atraso
        Lending onTimeLending = createLendingStub(0, 0, null);
        assertThrows(LendingForbiddenException.class,
                () -> policy.validateCanRenew(onTimeLending, readerDetails, List.of(onTimeLending, overdueLending)));
    }

    @Test
    @DisplayName("Section 2.5: A returned lending cannot be renewed")
    void testValidateCanRenewReturnedLendingForbidden() {
        // Secção 2.5: Se já tem data de devolução (não nula), não pode ser renovado
        Lending returnedLending = createLendingStub(0, 0, LocalDate.now());

        assertThrows(LendingForbiddenException.class,
                () -> policy.validateCanRenew(returnedLending, readerDetails, List.of()));
    }

    @Test
    @DisplayName("Section 5.3: Invalid parameter values throw IllegalArgumentException")
    void testParameterConstraintsValidation() {
        // Secção 5.3 — BVA de parâmetros inválidos (fronteiras <= 0 ou < 0 devem lançar IllegalArgumentException):
        // MaxActiveLendings > 0 (testa fronteira 0 e negativo -1)
        assertThrows(IllegalArgumentException.class, () -> new StandardLendingPolicy(0, 15, 2, 15));
        assertThrows(IllegalArgumentException.class, () -> new StandardLendingPolicy(-1, 15, 2, 15));

        // LendingPeriod > 0 (testa fronteira 0 e negativo -5)
        assertThrows(IllegalArgumentException.class, () -> new StandardLendingPolicy(3, 0, 2, 15));
        assertThrows(IllegalArgumentException.class, () -> new StandardLendingPolicy(3, -5, 2, 15));

        // MaxRenewals >= 0 (0 é válido como testado acima; -1 é a fronteira inválida imediata)
        assertThrows(IllegalArgumentException.class, () -> new StandardLendingPolicy(3, 15, -1, 15));

        // RenewalPeriod > 0 (testa fronteira 0 e negativo -3)
        assertThrows(IllegalArgumentException.class, () -> new StandardLendingPolicy(3, 15, 2, 0));
        assertThrows(IllegalArgumentException.class, () -> new StandardLendingPolicy(3, 15, 2, -3));

        // Mesmas validações de fronteira através dos setters em runtime
        assertThrows(IllegalArgumentException.class, () -> policy.setLendingDurationInDays(0));
        assertThrows(IllegalArgumentException.class, () -> policy.setMaxSimultaneousLendings(0));
        assertThrows(IllegalArgumentException.class, () -> policy.setMaxRenewals(-1));
        assertThrows(IllegalArgumentException.class, () -> policy.setRenewalPeriodInDays(0));
    }
}
