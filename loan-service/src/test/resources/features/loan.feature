Feature: Book loan management

  Scenario: Borrow an available book
    Given the book is available
    When the user requests a loan
    Then the loan is accepted

  Scenario: Borrow an unavailable book
    Given the book is unavailable
    When the user requests a loan
    Then the loan is rejected

  Scenario: Borrow a nonexistent book
    Given the book does not exist
    When the user requests a loan
    Then the loan is rejected