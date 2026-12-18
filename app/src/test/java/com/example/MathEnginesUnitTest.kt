package com.example

import com.example.math.AlgebraMode
import com.example.math.AlgebraResult
import com.example.math.AlgebraSolverEngine
import com.example.math.CalcDisplayMode
import com.example.math.CalculatorEngine
import com.example.math.MathEvalException
import com.example.math.NumberDomain
import com.example.math.RationalizeEngine
import com.example.math.RepeatingDecimalEngine
import com.example.math.SetVisualizerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEnginesUnitTest {

    // --- Calculator Regression & Audit Fix Tests ---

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

    @Test
    fun calculator_surd_conjugates_and_tiny_scientific_precision_fixes() {
        // Exact symbolic surd binomial products, powers, and division rationalization
        assertEquals("-1", CalculatorEngine.evaluate("(1 + √(2)) × (1 - √(2))").exactText)
        assertEquals("(1/2)√2", CalculatorEngine.evaluate("1 / √(2)").exactText)
        assertEquals("2 - √3", CalculatorEngine.evaluate("1 / (2 + √(3))").exactText)
        assertEquals("3 + 2√2", CalculatorEngine.evaluate("(1 + √(2))^2").exactText)

        // Tiny non-terminating rational scientific formatting preserves significant digits
        val tiny = CalculatorEngine.evaluate("1 / (3 × 10^18)")
        val sci = tiny.displayFor(CalcDisplayMode.SCIENTIFIC)
        assertTrue("Expected ~3.33... × 10^-19, got: $sci", sci.startsWith("3.33333333") && sci.endsWith("× 10^-19"))
    }

    @Test(expected = MathEvalException.DivisionByZero::class)
    fun calculator_division_by_zero_throws() {
        CalculatorEngine.evaluate("5 / (3 - 3)")
    }

    @Test(expected = MathEvalException.DomainError::class)
    fun calculator_even_root_negative_throws() {
        CalculatorEngine.evaluate("√(-9)")
    }

    // --- Expanded Algebra Solver & Audit Fix Tests ---

    @Test
    fun algebra_linear_basic_fractions_parens_and_simplification() {
        assertEquals("x = 5", AlgebraSolverEngine.solve("3x + 5 = 20").formatDisplay())
        assertEquals("x = 4", AlgebraSolverEngine.solve("2(x + 3) = 14").formatDisplay())
        assertEquals("x = 8", AlgebraSolverEngine.solve("x/2 + 3 = 7").formatDisplay())
        assertEquals("x = 2/3", AlgebraSolverEngine.solve("3x + 2 = 4").formatDisplay())
        assertEquals("x = 2", AlgebraSolverEngine.solve("(x + 1)^2 - x^2 = 5").formatDisplay())
    }

    @Test
    fun algebra_out_of_order_substitution_and_cancelling_denominators_fixes() {
        // Out-of-order dependent substitutions
        assertEquals("5", AlgebraSolverEngine.solve("y + x; y = x + 1; x = 2").formatDisplay())

        // Rational equation where fractional term cancels after clearing denominators
        assertEquals("x = 2", AlgebraSolverEngine.solve("x + 1/x = 1/x + 2").formatDisplay())
        // Excluded value x = 0 must still be rejected
        assertTrue(AlgebraSolverEngine.solve("x + 1/x = 1/x") is AlgebraResult.NoSolution)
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

        val ext1 = AlgebraSolverEngine.solve("x/(x - 2) = 2/(x - 2) + 3")
        assertTrue(ext1 is AlgebraResult.NoSolution)

        val ext2 = AlgebraSolverEngine.solve("1/(x - 1) + 1/(x + 1) = 2/(x^2 - 1)")
        assertTrue(ext2 is AlgebraResult.NoSolution)

        assertEquals("x = 4", AlgebraSolverEngine.solve("(x^2 - 1)/(x - 1) = 5").formatDisplay())
        assertTrue(AlgebraSolverEngine.solve("(x^2 - 1)/(x - 1) = 2") is AlgebraResult.NoSolution)
    }

    @Test
    fun algebra_polynomial_simplify_expand_factor_and_substitution() {
        assertEquals("5x", AlgebraSolverEngine.solve("2x + 3x", AlgebraMode.AUTO).formatDisplay())
        assertEquals("8x² + 5x - 4", AlgebraSolverEngine.solve("3x^2 - 2x + 5x^2 + 7x - 4", AlgebraMode.SIMPLIFY).formatDisplay())

        assertEquals("x² + 5x + 6", AlgebraSolverEngine.solve("(x + 2)(x + 3)", AlgebraMode.AUTO).formatDisplay())
        assertEquals("4x² - 4x + 1", AlgebraSolverEngine.solve("(2x - 1)^2", AlgebraMode.SIMPLIFY).formatDisplay())

        assertEquals("3x(2x + 3)", AlgebraSolverEngine.solve("6x^2 + 9x", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x - 3)(x + 3)", AlgebraSolverEngine.solve("x^2 - 9", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(2x - 3y)(2x + 3y)", AlgebraSolverEngine.solve("4x^2 - 9y^2", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x - 3)²", AlgebraSolverEngine.solve("x^2 - 6x + 9", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x + 2)(x + 3)", AlgebraSolverEngine.solve("x^2 + 5x + 6", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(x - 2)(x² + 2x + 4)", AlgebraSolverEngine.solve("x^3 - 8", AlgebraMode.FACTOR).formatDisplay())
        assertEquals("(a + b)(x + y)", AlgebraSolverEngine.solve("ax + ay + bx + by", AlgebraMode.FACTOR).formatDisplay())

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

    // --- Set & Inequality Visualizer Regression & Audit Fix Tests ---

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
    fun sets_union_intersection_and_discrete_difference_fix() {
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

        // Punches discrete point {1} out of continuous interval [0, 3]
        val diffRes = SetVisualizerEngine.evaluate("{x ∈ ℝ | 0 ≤ x ≤ 3} - {1}")
        assertEquals("[0, 1) ∪ (1, 3]", diffRes.displayResult)
    }

    @Test(expected = MathEvalException.SyntaxError::class)
    fun sets_invalid_syntax_throws() {
        SetVisualizerEngine.evaluate("A = {x ∈ ℝ | 2 < }")
    }

    // --- Repeating Decimal to Fraction Tests (Exact 9s-and-0s Method) ---

    @Test
    fun repeating_pure_mixed_negative_and_integer_cases() {
        assertEquals("1/3", RepeatingDecimalEngine.parseAndConvert("0.(3)").simplifiedText)
        assertEquals("3/11", RepeatingDecimalEngine.parseAndConvert("0.(27)").simplifiedText)
        assertEquals("1/6", RepeatingDecimalEngine.parseAndConvert("0.1(6)").simplifiedText)
        assertEquals("129/55", RepeatingDecimalEngine.parseAndConvert("2.3(45)").simplifiedText)
        assertEquals("-1/7", RepeatingDecimalEngine.parseAndConvert("-0.(142857)").simplifiedText)
        assertEquals("-69/55", RepeatingDecimalEngine.parseAndConvert("-1.25(45)").simplifiedText)
    }

    @Test
    fun repeating_edge_cases_all_zeros_all_nines_and_long_periods() {
        assertEquals("1/2", RepeatingDecimalEngine.parseAndConvert("0.5(0)").simplifiedText)
        assertEquals("1", RepeatingDecimalEngine.parseAndConvert("0.(9)").simplifiedText)
        assertEquals("1/5", RepeatingDecimalEngine.parseAndConvert("0.1(9)").simplifiedText)
        assertEquals("1/9900", RepeatingDecimalEngine.parseAndConvert("0.00(01)").simplifiedText)

        // Long 18-digit period tests exact BigInteger arithmetic without floating-point overflow
        val longBlock = "123456789012345678"
        val longRes = RepeatingDecimalEngine.convert(
            isNegative = false,
            integerPart = "0",
            nonRepeatingPart = "5",
            repeatingPart = longBlock,
            includeSteps = false,
        )
        assertEquals("5123456789012345673", longRes.unsimplifiedNumerator.toString())
        assertEquals("9999999999999999990", longRes.unsimplifiedDenominator.toString())
        assertFalse(longRes.simplifiedFraction.isInteger)
    }

    @Test
    fun repeating_notation_variants_and_steps_toggle() {
        assertEquals("1/6", RepeatingDecimalEngine.parseAndConvert("0.1[6]").simplifiedText)
        assertEquals("1/6", RepeatingDecimalEngine.parseAndConvert("0.16\u0304").simplifiedText)
        assertEquals("69/550", RepeatingDecimalEngine.parseAndConvert("0.12545454...").simplifiedText)

        val noSteps = RepeatingDecimalEngine.parseAndConvert("0.1(6)", includeSteps = false)
        assertTrue(noSteps.steps.isEmpty())

        val withSteps = RepeatingDecimalEngine.parseAndConvert("0.1(6)", includeSteps = true)
        assertEquals("1/6", withSteps.simplifiedText)
        assertEquals(6, withSteps.steps.size)
        assertTrue(withSteps.steps.any { it.mathExpression?.contains("90x = 15") == true })
        assertTrue(withSteps.steps.any { it.mathExpression?.contains("1/6") == true })
    }

    @Test(expected = MathEvalException.SyntaxError::class)
    fun repeating_rejects_ambiguous_ellipsis() {
        RepeatingDecimalEngine.parseAndConvert("0.123...")
    }

    @Test(expected = MathEvalException.SyntaxError::class)
    fun repeating_rejects_empty_repeating_block() {
        RepeatingDecimalEngine.convert(false, "1", "2", "")
    }

    // --- Rationalize Denominator Tests (Square Roots Only) ---

    @Test
    fun rationalize_monomial_and_radical_simplification() {
        val r1 = RationalizeEngine.rationalize("1", "√(2)", includeSteps = false)
        assertEquals("√2 / 2", r1.finalText)
        assertEquals("√2", r1.conjugateText)
        assertFalse(r1.alreadyRational)

        val r2 = RationalizeEngine.rationalize("6", "√(8)", includeSteps = false)
        assertEquals("3√2 / 2", r2.finalText)

        val r3 = RationalizeEngine.rationalize("1", "3√(5)", includeSteps = false)
        assertEquals("√5 / 15", r3.finalText)
    }

    @Test
    fun rationalize_binomial_single_and_double_radicals_and_negatives() {
        val b1 = RationalizeEngine.rationalize("1", "2 + √(3)", includeSteps = false)
        assertEquals("2 - √3", b1.finalText)
        assertEquals("2 - √3", b1.conjugateText)

        val b2 = RationalizeEngine.rationalize("1", "√(5) - √(2)", includeSteps = false)
        assertEquals("(√2 + √5) / 3", b2.finalText)
        assertEquals("√2 + √5", b2.conjugateText)

        val b3 = RationalizeEngine.rationalize("2 + √(3)", "√(5) + √(2)", includeSteps = false)
        assertEquals("(2√5 + √15 - 2√2 - √6) / 3", b3.finalText)

        val b4 = RationalizeEngine.rationalize("-3", "√(2) - 3", includeSteps = false)
        assertEquals("(9 + 3√2) / 7", b4.finalText)
    }

    @Test
    fun rationalize_already_rational_and_steps_toggle() {
        val r = RationalizeEngine.rationalize("√(8)", "2", includeSteps = true)
        assertTrue(r.alreadyRational)
        assertEquals("√2", r.finalText)
        assertNull(r.conjugateText)
        assertTrue(r.steps.size >= 2)

        val noSteps = RationalizeEngine.rationalize("1", "√(5) - √(2)", includeSteps = false)
        assertTrue(noSteps.steps.isEmpty())

        val withSteps = RationalizeEngine.rationalize("1", "√(5) - √(2)", includeSteps = true)
        assertEquals(6, withSteps.steps.size)
        assertNotNull(withSteps.conjugateText)
        assertTrue(withSteps.steps.any { it.mathExpression?.contains("= 3") == true })
    }

    @Test(expected = MathEvalException.DivisionByZero::class)
    fun rationalize_zero_radical_difference_denominator_throws() {
        RationalizeEngine.rationalize("1", "√(8) - 2√(2)")
    }

    @Test(expected = MathEvalException.DomainError::class)
    fun rationalize_negative_radicand_throws() {
        RationalizeEngine.rationalize("1", "√(-2)")
    }

    @Test(expected = MathEvalException.UnsupportedError::class)
    fun rationalize_higher_order_roots_rejected() {
        RationalizeEngine.rationalize("1", "∛(2)")
    }
}
