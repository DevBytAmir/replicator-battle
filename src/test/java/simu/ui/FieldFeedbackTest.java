package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FieldFeedbackTest {

    @Test
    void noMessageWhenTheValueWasAppliedAsEntered() {
        assertEquals("", FieldFeedback.clamped("HP", 10, 10));
    }

    @Test
    void aClampedValueNamesTheFieldAndTheValueUsed() {
        assertEquals("Death % can't be 150.00; using 100.00.", FieldFeedback.clamped("Death %", 150, 100));
        assertEquals("Attack can't be -5.00; using 0.00.", FieldFeedback.clamped("Attack", -5, 0));
    }

    @Test
    void textThatIsNotANumberKeepsTheOldValue() {
        assertEquals("Mutation cap must be a number; kept 25.00.", FieldFeedback.notANumber("Mutation cap", 25));
    }
}
