package org.Cry_Legende.sHCommands.conditions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExpressionTest {
    @Test
    public void testEquality() {
        Expression expression = new Expression("10 = 10");
        assertTrue(expression.evaluate());
    }

    @Test
    public void testGreaterThan() {
        Expression expression = new Expression("10 > 9");
        assertTrue(expression.evaluate());
    }

    @Test
    public void testLessThan() {
        Expression expression = new Expression("9 < 11");
        assertTrue(expression.evaluate());
    }

    @Test
    public void testOr() {
        Expression expression = new Expression("9 < 11 | 9 = 9");
        assertTrue(expression.evaluate());
    }

    @Test
    public void testAnd() {
        Expression expression = new Expression("9 < 11 | 9 = 9");
        assertTrue(expression.evaluate());
    }

    @Test
    public void testNot() {
        Expression expression = new Expression("!(1 > 10)");
        assertTrue(expression.evaluate());
    }

    @Test
    public void testBrackets() {
        Expression expression = new Expression("!(1 < 1 | 2 < 1) & 4 > 1");
        assertTrue(expression.evaluate());
    }

    @Test
    public void testMissedPlaceholder() {
        assertThrows(Expression.ParseException.class, () -> new Expression("(1 = 1 | 2 < 1) & -ping- > 1"));
    }

    /** Les conditions écrites dans les récompenses de vote, les files de commandes et les caisses (-perm:...- déjà remplacé). */
    @Test
    public void testPermissionConditionsOfTheRewards() {
        assertTrue(new Expression("0.0=0").evaluate());
        assertFalse(new Expression("1.0=0").evaluate());
        assertTrue(new Expression("1.0=1").evaluate());
        assertFalse(new Expression("0.0=1").evaluate());
    }

    @Test
    public void testDocumentedExamples() {
        assertTrue(new Expression("(150.0<300&150.0>100)&20.0>15.0").evaluate());
        assertFalse(new Expression("(350.0<300&350.0>100)&20.0>15.0").evaluate());
        assertTrue(new Expression("!(1.0=0)").evaluate());
    }

    /** Une condition qui n'est pas une comparaison est refusée à la lecture, avec une raison lisible, jamais au moment de l'évaluer. */
    @Test
    public void testUnreadableConditions() {
        for (String condition : new String[] {"", "1", "1 234<300", "(1=1))", "1=1 2", "1=", "=1", "%placeholder%<300", "1&1=1", "1=1&", "|1=1", "!", "()", "(1=1"}) {
            assertThrows(Expression.ParseException.class, () -> new Expression(condition), condition);
        }
    }
}
