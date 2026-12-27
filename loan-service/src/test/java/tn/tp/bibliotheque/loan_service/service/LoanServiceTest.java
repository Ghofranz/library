
package tn.tp.bibliotheque.loan_service.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import tn.tp.bibliotheque.loan_service.config.RabbitConfig;
import tn.tp.bibliotheque.loan_service.dto.BookDto;
import tn.tp.bibliotheque.loan_service.dto.LoanNotification;
import tn.tp.bibliotheque.loan_service.entity.Loan;
import tn.tp.bibliotheque.loan_service.repository.LoanRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private LoanService loanService;

    private static final String TOKEN = "test-token";
    private static final String URL = "http://localhost:8082";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                loanService, "bookServiceUrl", URL);
    }

    @Test
    void shouldCreateLoanWhenBookIsAvailable() {

        BookDto book = mock(BookDto.class);
        when(book.isDisponible()).thenReturn(true);
        when(book.getTitre()).thenReturn("Java");

        when(restTemplate.exchange(
                eq(URL + "/books/1"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(BookDto.class)
        )).thenReturn(ResponseEntity.ok(book));

        when(loanRepository.save(any(Loan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, Object> result =
                loanService.createLoan(1L, "Ahmed", TOKEN);

        assertEquals(true, result.get("success"));
        assertNotNull(result.get("loan"));

        verify(loanRepository).save(any(Loan.class));

        verify(restTemplate).exchange(
                eq(URL + "/books/1/disponibilite"),
                eq(HttpMethod.PATCH),
                any(HttpEntity.class),
                eq(Object.class)
        );

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitConfig.EXCHANGE),
                eq(RabbitConfig.ROUTING_KEY),
                any(LoanNotification.class)
        );
    }

    @Test
    void shouldRejectLoanWhenBookIsUnavailable() {

        BookDto book = mock(BookDto.class);
        when(book.isDisponible()).thenReturn(false);

        when(restTemplate.exchange(
                eq(URL + "/books/1"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(BookDto.class)
        )).thenReturn(ResponseEntity.ok(book));

        Map<String, Object> result =
                loanService.createLoan(1L, "Ahmed", TOKEN);

        assertEquals(false, result.get("success"));
        assertEquals("Le livre n'est pas disponible",
                result.get("message"));

        verify(loanRepository, never()).save(any());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void shouldRejectLoanWhenBookDoesNotExist() {

        when(restTemplate.exchange(
                eq(URL + "/books/99"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(BookDto.class)
        )).thenReturn(ResponseEntity.notFound().build());

        Map<String, Object> result =
                loanService.createLoan(99L, "Ahmed", TOKEN);

        assertEquals(false, result.get("success"));
        assertEquals("Livre non trouvé", result.get("message"));

        verify(loanRepository, never()).save(any());
    }

    @Test
    void shouldReturnBookSuccessfully() {

        Loan loan = new Loan(
                1L,
                "Ahmed",
                LocalDateTime.now().minusDays(2),
                LocalDateTime.now().plusDays(12)
        );

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        BookDto book = mock(BookDto.class);
        when(book.getTitre()).thenReturn("Java");

        when(restTemplate.exchange(
                eq(URL + "/books/1"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(BookDto.class)
        )).thenReturn(ResponseEntity.ok(book));

        Map<String, Object> result =
                loanService.returnBook(1L, TOKEN);

        assertEquals(true, result.get("success"));
        assertEquals(Loan.LoanStatus.RETOURNE, loan.getStatus());
        assertNotNull(loan.getDateRetourEffective());

        verify(loanRepository).save(loan);
    }

    @Test
    void shouldRejectReturnWhenLoanDoesNotExist() {

        when(loanRepository.findById(99L))
                .thenReturn(Optional.empty());

        Map<String, Object> result =
                loanService.returnBook(99L, TOKEN);

        assertEquals(false, result.get("success"));
        assertEquals("Emprunt non trouvé", result.get("message"));

        verify(loanRepository, never()).save(any());
    }

    @Test
    void shouldRejectAlreadyReturnedBook() {

        Loan loan = new Loan(
                1L,
                "Ahmed",
                LocalDateTime.now().minusDays(5),
                LocalDateTime.now().plusDays(9)
        );

        loan.setStatus(Loan.LoanStatus.RETOURNE);

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        Map<String, Object> result =
                loanService.returnBook(1L, TOKEN);

        assertEquals(false, result.get("success"));
        assertEquals("Ce livre a déjà été retourné",
                result.get("message"));

        verify(loanRepository, never()).save(any());
    }

    @Test
    void shouldMarkLateReturn() {

        Loan loan = new Loan(
                1L,
                "Ahmed",
                LocalDateTime.now().minusDays(20),
                LocalDateTime.now().minusDays(6)
        );

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        Map<String, Object> result =
                loanService.returnBook(1L, TOKEN);

        assertEquals(true, result.get("success"));
        assertEquals(Loan.LoanStatus.EN_RETARD, loan.getStatus());

        verify(loanRepository).save(loan);
    }

    @Test
    void shouldGetAllLoans() {

        when(loanRepository.findAll()).thenReturn(List.of());

        assertTrue(loanService.getAllLoans().isEmpty());

        verify(loanRepository).findAll();
    }
}
