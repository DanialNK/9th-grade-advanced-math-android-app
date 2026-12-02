package com.example

import com.example.math.AlgebraResult
import com.example.math.AlgebraSolverEngine
import com.example.math.CalcDisplayMode
import com.example.math.CalculatorEngine
import com.example.math.MathEvalException
import com.example.math.NumberDomain
import com.example.math.SetVisualizerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEnginesUnitTest {

    // --- Calculator Tests ---

    @Test
    fun calculator_fraction_and_decimal_modes() {
        val res = CalculatorEngine.evaluate("1/2 + 1/4")
        assertEquals("3/4", res.displayFor(CalcDisplayMode.FRACTION))
        assertEquals("0.75", res.displayFor(CalcDisplayMode.DECIMAL))
        assertTrue(res.isExactRational)
    }

    @Test
    fun calculator_scientific_notation_large_and_small() {
        val large = CalculatorEngine.evaluate("125000")
        assertEquals("1.25 × 10^5", large.displayFor(CalcDisplayMode.SCIENTIFIC))

        val small = CalculatorEngine.evaluate("0.00045")
        assertEquals("4.5 × 10^-4", small.displayFor(CalcDisplayMode.SCIENTIFIC))

        val sciInput = CalculatorEngine.evaluate("1.25×10^5 + 5000")
        assertEquals("130000", sciInput.exactText)
    }

    @Test
    fun calculator_roots_powers_abs_and_pi() {
        assertEquals("17", CalculatorEngine.evaluate("(2 + 3) × 4 − 6 ÷ 2").exactText)
        assertEquals("512", CalculatorEngine.evaluate("2^3^2").exactText)
        assertEquals("1", CalculatorEngine.evaluate("√(16) + ∛(-27)").exactText)
        assertEquals("2√2", CalculatorEngine.evaluate("√(8)").exactText)
        assertEquals("5π/2", CalculatorEngine.evaluate("2π + π/2").exactText)
        assertEquals("10", CalculatorEngine.evaluate("2|-5|").exactText)
        assertEquals("2", CalculatorEngine.evaluate("root(4, 16)").exactText)
    }

    @Test(expected = MathEvalException.DivisionByZero::class)
    fun calculator_division_by_zero_throws() {
        CalculatorEngine.evaluate("5 / (3 - 3)")
    }

    @Test(expected = MathEvalException.DomainError::class)
    fun calculator_even_root_negative_throws() {
        CalculatorEngine.evaluate("√(-9)")
    }

    // --- Algebra Solver Tests ---

    @Test
    fun algebra_single_linear_equation() {
        val res = AlgebraSolverEngine.solve("2x + 5 = 15")
        assertEquals("x = 5", res.formatDisplay())

        val frac = AlgebraSolverEngine.solve("3x + 2 = 4")
        assertEquals("x = 2/3", frac.formatDisplay())
    }

    @Test
    fun algebra_two_and_three_variable_systems() {
        val sys2 = AlgebraSolverEngine.solve("x + y = 5\nx - y = 1")
        assertEquals("x = 3\ny = 2", sys2.formatDisplay())

        val sys3 = AlgebraSolverEngine.solve("x + y + z = 6\n2x - y + z = 3\nx + 2y - z = 2")
        assertEquals("x = 1\ny = 2\nz = 3", sys3.formatDisplay())
    }

    @Test
    fun algebra_no_solution_and_infinite_solutions() {
        val noSol = AlgebraSolverEngine.solve("x + y = 1\nx + y = 2")
        assertTrue(noSol is AlgebraResult.NoSolution)
        assertEquals("جواب ندارد", noSol.formatDisplay())

        val infSol = AlgebraSolverEngine.solve("x + y = 2\n2x + 2y = 4")
        assertTrue(infSol is AlgebraResult.InfiniteSolutions)
        assertEquals("بی‌شمار جواب دارد", infSol.formatDisplay())
    }

    @Test
    fun algebra_absolute_value_equations_and_inequalities() {
        val absEq = AlgebraSolverEngine.solve("|x - 3| = 5")
        assertEquals("x = -2  یا  x = 8", absEq.formatDisplay())

        val nestedAbsEq = AlgebraSolverEngine.solve("||x - 1| - 2| = 3")
        assertEquals("x = -4  یا  x = 6", nestedAbsEq.formatDisplay())

        val absNoSol = AlgebraSolverEngine.solve("|x - 1| + |x + 1| = 1")
        assertTrue(absNoSol is AlgebraResult.NoSolution)

        val absIneq = AlgebraSolverEngine.solve("|x - 2| < 4")
        assertEquals("x ∈ (-2, 6)", absIneq.formatDisplay())

        val compoundIneq = AlgebraSolverEngine.solve("2 < |x - 2| < 6")
        assertEquals("x ∈ (-4, 0) ∪ (4, 8)", compoundIneq.formatDisplay())
    }

    // --- Set & Inequality Visualizer Tests ---

    @Test
    fun sets_sampad_compound_abs_set_builder() {
        val res1 = SetVisualizerEngine.evaluate("A = {x ∈ ℝ | 2 < |x - 2| < 6}")
        assertEquals("A = (-4, 0) ∪ (4, 8)", res1.displayResult)
        assertEquals(NumberDomain.REAL, res1.domain)
        assertTrue(res1.resultSet.hasContinuousReal)

        // Alternative variable B and descending inequality order
        val res2 = SetVisualizerEngine.evaluate("A = {B ∈ ℝ | 6 > |B - 2| > 2}")
        assertEquals("A = (-4, 0) ∪ (4, 8)", res2.displayResult)
    }

    @Test
    fun sets_integer_and_natural_discrete_domains() {
        val intRes = SetVisualizerEngine.evaluate("A = {x ∈ ℤ | -2 ≤ x ≤ 2}")
        assertEquals("A = {-2, -1, 0, 1, 2}", intRes.displayResult)
        assertTrue(intRes.resultSet.hasDiscreteOnly)

        val natRes = SetVisualizerEngine.evaluate("A = {x ∈ ℕ | -2 ≤ x ≤ 3}")
        assertEquals("A = {1, 2, 3}", natRes.displayResult)
        assertTrue(natRes.resultSet.hasDiscreteOnly)

        val emptyInt = SetVisualizerEngine.evaluate("A = {x ∈ ℤ | 0 < x < 1}")
        assertEquals("A = ∅", emptyInt.displayResult)
    }

    @Test
    fun sets_rational_preserves_restriction() {
        val ratRes = SetVisualizerEngine.evaluate("A = {x ∈ ℚ | -1 < x ≤ 3}")
        assertEquals("A = {x ∈ ℚ | x ∈ (-1, 3]}", ratRes.displayResult)
        assertTrue(ratRes.resultSet.hasDenseRational)
    }

    @Test
    fun sets_union_and_intersection_operations() {
        val unionRes = SetVisualizerEngine.evaluate(
            "A = {x ∈ ℝ | -2 ≤ x < 4}\nB = {x ∈ ℝ | 1 < x ≤ 6}\nA ∪ B"
        )
        assertEquals("[-2, 6]", unionRes.displayResult)

        val interRes = SetVisualizerEngine.evaluate(
            "A = {x ∈ ℝ | -2 ≤ x < 4}\nB = {x ∈ ℝ | 1 < x ≤ 6}\nA ∩ B"
        )
        assertEquals("(1, 4)", interRes.displayResult)

        val mixedInter = SetVisualizerEngine.evaluate("{x ∈ ℝ | -3 < x ≤ 2} ∩ {x ∈ ℤ | -1 ≤ x ≤ 5}")
        assertEquals("{-1, 0, 1, 2}", mixedInter.displayResult)
        assertTrue(mixedInter.resultSet.hasDiscreteOnly)
    }

    @Test(expected = MathEvalException.SyntaxError::class)
    fun sets_invalid_syntax_throws() {
        SetVisualizerEngine.evaluate("A = {x ∈ ℝ | 2 < }")
    }
}
