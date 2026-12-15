package tn.tp.bibliotheque.loan_service.bdd;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import tn.tp.bibliotheque.loan_service.dto.BookDto;
import tn.tp.bibliotheque.loan_service.entity.Loan;
import tn.tp.bibliotheque.loan_service.repository.LoanRepository;
import tn.tp.bibliotheque.loan_service.service.LoanService;

import java.util.Map;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

public class LoanSteps {

    private final LoanRepository repository =
            mock(LoanRepository.class);

    private final RestTemplate restTemplate =
            mock(RestTemplate.class);

    private final RabbitTemplate rabbitTemplate =
            mock(RabbitTemplate.class);

    private final LoanService loanService =
            new LoanService(repository, restTemplate, rabbitTemplate);

    private Map<String, Object> result;

    public LoanSteps() {
        ReflectionTestUtils.setField(
                loanService,
                "bookServiceUrl",
                "http://localhost:8082"
        );
    }

    @Given("the book is available")
    public void bookAvailable() {
        configureBook(true);

        when(repository.save(any(Loan.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    @Given("the book is unavailable")
    public void bookUnavailable() {
        configureBook(false);
    }

    @Given("the book does not exist")
    public void bookDoesNotExist() {
        when(restTemplate.exchange(
                anyString(),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(BookDto.class)
        )).thenReturn(ResponseEntity.notFound().build());
    }

    @When("the user requests a loan")
    public void requestLoan() {
        result = loanService.createLoan(
                1L, "Ahmed", "test-token");
    }

    @Then("the loan is accepted")
    public void loanAccepted() {
        assertEquals(true, result.get("success"));
        verify(repository).save(any(Loan.class));
    }

    @Then("the loan is rejected")
    public void loanRejected() {
        assertEquals(false, result.get("success"));
        verify(repository, never()).save(any());
    }

    private void configureBook(boolean available) {
        BookDto book = mock(BookDto.class);
        when(book.isDisponible()).thenReturn(available);

        when(restTemplate.exchange(
                anyString(),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(BookDto.class)
        )).thenReturn(ResponseEntity.ok(book));
    }
}