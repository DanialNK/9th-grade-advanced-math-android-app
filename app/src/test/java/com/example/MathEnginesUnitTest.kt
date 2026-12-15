package com.example

import com.example.math.AlgebraMode
import com.example.math.AlgebraResult
import com.example.math.AlgebraSolverEngine
import com.example.math.CalcDisplayMode
import com.example.math.CalculatorEngine
import com.example.math.MathEvalException
import com.example.math.NumberDomain
import com.example.math.SetVisualizerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEnginesUnitTest {

    // --- Calculator Regression Tests ---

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

    // --- Expanded Algebra Solver Tests ---

    @Test
    fun algebra_linear_basic_fractions_parens_and_simplification() {
        assertEquals("x = 5", AlgebraSolverEngine.solve("3x + 5 = 20").formatDisplay())
        assertEquals("x = 4", AlgebraSolverEngine.solve("2(x + 3) = 14").formatDisplay())
        assertEquals("x = 8", AlgebraSolverEngine.solve("x/2 + 3 = 7").formatDisplay())
        assertEquals("x = 2/3", AlgebraSolverEngine.solve("3x + 2 = 4").formatDisplay())
        // Quadratic terms cancel out leaving degree 1 equation:
        assertEquals("x = 2", AlgebraSolverEngine.solve("(x + 1)^2 - x^2 = 5").formatDisplay())
    }

    @Test
    fun algebra_parametric_linear_equations() {
        val res1 = AlgebraSolverEngine.solve("ax + b = 0")
        assertTrue(res1 is AlgebraResult.ParametricSolution)
        val p1 = res1 as AlgebraResult.ParametricSolution
        assertEquals("x", p1.variable)
        assertEquals("a ≠ 0", p1.condition)
        assertEquals("-b / a", p1.generalSolution)
        assertTrue(p1.specialCases.any { it.contains("a = 0") })

        val res2 = AlgebraSolverEngine.solve("(a - 2)x = 4")
        assertTrue(res2 is AlgebraResult.ParametricSolution)
        val p2 = res2 as AlgebraResult.ParametricSolution
        assertEquals("a ≠ 2", p2.condition)
        assertEquals("4 / (a - 2)", p2.generalSolution)
        assertTrue(p2.specialCases.any { it.contains("a = 2") && it.contains("جواب ندارد") })

        val res3 = AlgebraSolverEngine.solve("2x + a = 6")
        assertTrue(res3 is AlgebraResult.ExpressionResult)
        assertEquals("x = -(1/2)a + 3", res3.formatDisplay())
    }

    @Test
    fun algebra_two_and_three_variable_systems() {
        val sys2 = AlgebraSolverEngine.solve("x + y = 5\nx - y = 1")
        assertEquals("x = 3\ny = 2", sys2.formatDisplay())

        val sys3 = AlgebraSolverEngine.solve("x + y + z = 6\n2x - y + z = 3\nx + 2y - z = 2")
        assertEquals("x = 1\ny = 2\nz = 3", sys3.formatDisplay())
    }

    @Test
    fun algebra_no_solution_infinite_and_underdetermined_systems() {
        val noSol = AlgebraSolverEngine.solve("x + y = 1\nx + y = 2")
        assertTrue(noSol is AlgebraResult.NoSolution)
        assertEquals("جواب ندارد", noSol.formatDisplay())

        val infSol = AlgebraSolverEngine.solve("x + y = 2\n2x + 2y = 4")
        assertTrue(infSol is AlgebraResult.InfiniteSolutions)
        assertEquals("بی‌شمار جواب دارد", infSol.formatDisplay())

        // Underdetermined 1 equation / 2 unknowns and 2 equations / 3 unknowns
        val under1 = AlgebraSolverEngine.solve("x + y = 5")
        assertTrue(under1 is AlgebraResult.InfiniteSolutions)

        val under2 = AlgebraSolverEngine.solve("x + y + z = 6\nx - y = 2")
        assertTrue(under2 is AlgebraResult.InfiniteSolutions)
    }

    @Test
    fun algebra_absolute_value_equations() {
        assertEquals("x = -5  یا  x = 5", AlgebraSolverEngine.solve("|x| = 5").formatDisplay())
        assertEquals("x = -2  یا  x = 8", AlgebraSolverEngine.solve("|x - 3| = 5").formatDisplay())
        assertEquals("x = -4  یا  x = 3", AlgebraSolverEngine.solve("|2x + 1| = 7").formatDisplay())
        assertEquals("x = 2", AlgebraSolverEngine.solve("|2x - 4| = 0").formatDisplay())
        assertTrue(AlgebraSolverEngine.solve("|x - 3| = -2") is AlgebraResult.NoSolution)

        // Variable on RHS rejects extraneous root x = 2 and keeps x = 4
        assertEquals("x = 4", AlgebraSolverEngine.solve("|x - 1| = 2x - 5").formatDisplay())

        val nestedAbsEq = AlgebraSolverEngine.solve("||x - 1| - 2| = 3")
        assertEquals("x = -4  یا  x = 6", nestedAbsEq.formatDisplay())

        val absNoSol = AlgebraSolverEngine.solve("|x - 1| + |x + 1| = 1")
        assertTrue(absNoSol is AlgebraResult.NoSolution)
    }

    @Test
    fun algebra_rational_equations_and_domain_restrictions() {
        assertEquals("x = 4", AlgebraSolverEngine.solve("2/(x - 1) + 1 = 5/(x - 1)").formatDisplay())
        assertEquals("x = 7", AlgebraSolverEngine.solve("(x + 1)/(x - 3) = 2").formatDisplay())
        assertEquals("x = -11", AlgebraSolverEngine.solve("3/(x + 2) = 5/(x - 4)").formatDisplay())

        // Extraneous solutions making denominator zero MUST be rejected
        val ext1 = AlgebraSolverEngine.solve("x/(x - 2) = 2/(x - 2) + 3")
        assertTrue(ext1 is AlgebraResult.NoSolution)

        val ext2 = AlgebraSolverEngine.solve("1/(x - 1) + 1/(x + 1) = 2/(x^2 - 1)")
        assertTrue(ext2 is AlgebraResult.NoSolution)

        // Removable hole still preserves restriction x != 1
        assertEquals("x = 4", AlgebraSolverEngine.solve("(x^2 - 1)/(x - 1) = 5").formatDisplay())
        assertTrue(AlgebraSolverEngine.solve("(x^2 - 1)/(x - 1) = 2") is AlgebraResult.NoSolution)
    }

    @Test
    fun algebra_polynomial_simplify_expand_factor_and_substitution() {
        // Simplify & combine like terms
        assertEquals("5x", AlgebraSolverEngine.solve("2x + 3x", AlgebraMode.AUTO).formatDisplay())
        assertEquals("8x² + 5x - 4", AlgebraSolverEngine.solve("3x^2 - 2x + 5x^2 + 7x - 4", AlgebraMode.SIMPLIFY).formatDisplay())

        // Expansion (degree > 1 allowed for expressions)
        assertEquals("x² + 5x + 6", AlgebraSolverEngine.solve("(x + 2)(x + 3)", AlgebraMode.AUTO).formatDisplay())
        assertEquals("4x² - 4x + 1", AlgebraSolverEngine.solve("(2x - 1)^2", AlgebraMode.SIMPLIFY).formatDisplay())

        // Factorization
        assertEquals("3x(2x + 3)", AlgebraSolverEngine.solve("6x^2 + 9x", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x - 3)(x + 3)", AlgebraSolverEngine.solve("x^2 - 9", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(2x - 3y)(2x + 3y)", AlgebraSolverEngine.solve("4x^2 - 9y^2", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x - 3)²", AlgebraSolverEngine.solve("x^2 - 6x + 9", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x + 2)(x + 3)", AlgebraSolverEngine.solve("x^2 + 5x + 6", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x - 2)(x² + 2x + 4)", AlgebraSolverEngine.solve("x^3 - 8", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(a + b)(x + y)", AlgebraSolverEngine.solve("ax + ay + bx + by", AlgebraMode.FACTOR).formatDisplay())

        // Substitution and numerical evaluation
        assertEquals("11", AlgebraSolverEngine.solve("3x + 5; x = 2").formatDisplay())
        assertEquals("4", AlgebraSolverEngine.solve("x^2 + 2xy + y^2; x = 3; y = -1").formatDisplay())
        assertEquals("7/2", AlgebraSolverEngine.solve("(2x + 1)/(x - 1); x = 3").formatDisplay())
    }

    @Test(expected = MathEvalException.DivisionByZero::class)
    fun algebra_substitution_into_zero_denominator_throws() {
        AlgebraSolverEngine.solve("1/(x - 2); x = 2")
    }

    @Test(expected = MathEvalException.UnsupportedError::class)
    fun algebra_excludes_inequalities() {
        AlgebraSolverEngine.solve("|x - 2| < 4")
    }

    @Test(expected = MathEvalException.UnsupportedError::class)
    fun algebra_excludes_quadratic_equations() {
        AlgebraSolverEngine.solve("x^2 - 5x + 6 = 0")
    }

    @Test(expected = MathEvalException.UnsupportedError::class)
    fun algebra_excludes_cubic_equations() {
        AlgebraSolverEngine.solve("x^3 - 8 = 0")
    }

    @Test
    fun algebra_step_by_step_toggle_respects_includeSteps_flag() {
        val withoutSteps = AlgebraSolverEngine.solveWithSteps("2(x + 3) = 14", includeSteps = false)
        assertEquals("x = 4", withoutSteps.result.formatDisplay())
        assertTrue(withoutSteps.steps.isEmpty())

        val withSteps = AlgebraSolverEngine.solveWithSteps("2(x + 3) = 14", includeSteps = true)
        assertEquals("x = 4", withSteps.result.formatDisplay())
        assertTrue(withSteps.steps.size >= 2)
        assertTrue(withSteps.steps.any { it.mathExpression?.contains("2x + 6 = 14") == true })

        val rationalSteps = AlgebraSolverEngine.solveWithSteps("x/(x - 2) = 2/(x - 2) + 3", includeSteps = true)
        assertTrue(rationalSteps.result is AlgebraResult.NoSolution)
        assertFalse(rationalSteps.steps.isEmpty())
        assertTrue(rationalSteps.steps.any { it.mathExpression?.contains("x ≠ 2") == true })

        val sysSteps = AlgebraSolverEngine.solveWithSteps("x + y = 5\nx - y = 1", includeSteps = true)
        assertEquals("x = 3\ny = 2", sysSteps.result.formatDisplay())
        assertTrue(sysSteps.steps.size >= 2)
    }

    // --- Set & Inequality Visualizer Regression Tests ---

    @Test
    fun sets_sampad_compound_abs_set_builder() {
        val res1 = SetVisualizerEngine.evaluate("A = {x ∈ ℝ | 2 < |x - 2| < 6}")
        assertEquals("A = (-4, 0) ∪ (4, 8)", res1.displayResult)
        assertEquals(NumberDomain.REAL, res1.domain)
        assertTrue(res1.resultSet.hasContinuousReal)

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
