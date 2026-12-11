package cn.iocoder.yudao.module.fms.service.salary;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link FmsSalaryCalculator} 的单元测试。
 *
 * 纯计算类，不访问数据库，覆盖七级累进预扣率表的各档边界、跨月累加、以及
 * AI-MEMORY.md 中记载过的历史 bug（likeLeft 用反导致无法跨月累加收入）对应场景。
 *
 * @author 芋道源码
 */
class FmsSalaryCalculatorTest {

    // ==================== percentOf ====================

    @Test
    void testPercentOf_normal() {
        // 10000 × 10.5% = 1050.00
        assertEquals(new BigDecimal("1050.00"), FmsSalaryCalculator.percentOf(
                BigDecimal.valueOf(10000), BigDecimal.valueOf(10.5)));
    }

    @Test
    void testPercentOf_roundingHalfUp() {
        // 100 × 33.335% = 33.335 -> 四舍五入保留两位 = 33.34（HALF_UP）
        assertEquals(new BigDecimal("33.34"), FmsSalaryCalculator.percentOf(
                BigDecimal.valueOf(100), new BigDecimal("33.335")));
    }

    @Test
    void testPercentOf_nullInputs() {
        assertEquals(BigDecimal.ZERO, FmsSalaryCalculator.percentOf(null, BigDecimal.TEN));
        assertEquals(BigDecimal.ZERO, FmsSalaryCalculator.percentOf(BigDecimal.TEN, null));
    }

    @Test
    void testPercentOf_zeroRate() {
        assertEquals(BigDecimal.ZERO, FmsSalaryCalculator.percentOf(BigDecimal.valueOf(10000), BigDecimal.ZERO));
    }

    // ==================== cumulativeTaxPayable：七级税率表边界 ====================

    @Test
    void testCumulativeTaxPayable_nonPositiveIncome() {
        // 应纳税所得额 <= 0 时不纳税
        assertEquals(BigDecimal.ZERO, FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.ZERO));
        assertEquals(BigDecimal.ZERO, FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(-100)));
    }

    @Test
    void testCumulativeTaxPayable_bracket1_lowerEdge() {
        // 第一档：(0, 36000]，税率 3%，速算扣除数 0。取 1 元验证下边界附近。
        assertEquals(new BigDecimal("0.03"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.ONE));
    }

    @Test
    void testCumulativeTaxPayable_bracket1_upperEdge() {
        // 第一档上限 36000：36000 × 3% - 0 = 1080.00
        assertEquals(new BigDecimal("1080.00"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(36000)));
    }

    @Test
    void testCumulativeTaxPayable_bracket2_justAboveLowerEdge() {
        // 超过 36000 进入第二档：36001 × 10% - 2520 = 1080.10
        assertEquals(new BigDecimal("1080.10"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(36001)));
    }

    @Test
    void testCumulativeTaxPayable_bracket2_upperEdge() {
        // 第二档上限 144000：144000 × 10% - 2520 = 11880.00
        assertEquals(new BigDecimal("11880.00"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(144000)));
    }

    @Test
    void testCumulativeTaxPayable_bracket3_upperEdge() {
        // 第三档上限 300000：300000 × 20% - 16920 = 43080.00
        assertEquals(new BigDecimal("43080.00"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(300000)));
    }

    @Test
    void testCumulativeTaxPayable_bracket4_upperEdge() {
        // 第四档上限 420000：420000 × 25% - 31920 = 73080.00
        assertEquals(new BigDecimal("73080.00"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(420000)));
    }

    @Test
    void testCumulativeTaxPayable_bracket5_upperEdge() {
        // 第五档上限 660000：660000 × 30% - 52920 = 145080.00
        assertEquals(new BigDecimal("145080.00"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(660000)));
    }

    @Test
    void testCumulativeTaxPayable_bracket6_upperEdge() {
        // 第六档上限 960000：960000 × 35% - 85920 = 250080.00
        assertEquals(new BigDecimal("250080.00"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(960000)));
    }

    @Test
    void testCumulativeTaxPayable_bracket7_veryHighIncome() {
        // 第七档（> 960000）：1000000 × 45% - 181920 = 268080.00
        assertEquals(new BigDecimal("268080.00"), FmsSalaryCalculator.cumulativeTaxPayable(BigDecimal.valueOf(1000000)));
    }

    // ==================== calcCumulativeTax：跨月累加 ====================

    @Test
    void testCalcCumulativeTax_firstMonth_belowThreshold() {
        // 1 月：收入 4000，减除 5000，尚未达到起征点，应纳税所得额为负，税额为 0
        FmsSalaryCalculator.CumulativeTaxResult r = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(4000), BigDecimal.valueOf(5000),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(new BigDecimal("-1000"), r.cumulativeTaxableIncome);
        assertEquals(BigDecimal.ZERO, r.cumulativeTaxPayable);
        assertEquals(BigDecimal.ZERO, r.taxAmount);
    }

    @Test
    void testCalcCumulativeTax_crossMonthAccumulation() {
        // 验证“跨月累加收入”这个曾经出现过 bug 的场景（likeLeft 用反导致无法累加）：
        // 1 月单月收入 20000，2 月单月收入 20000，累计收入必须是 40000，不能停在 20000。
        // 1 月：累计收入 20000，累计减除 5000（1 个月），无专项扣除。
        FmsSalaryCalculator.CumulativeTaxResult jan = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(20000), BigDecimal.valueOf(5000),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        // 应纳税所得额 = 20000 - 5000 = 15000；15000 × 3% = 450.00
        assertEquals(new BigDecimal("15000"), jan.cumulativeTaxableIncome);
        assertEquals(new BigDecimal("450.00"), jan.cumulativeTaxPayable);
        assertEquals(new BigDecimal("450.00"), jan.taxAmount);

        // 2 月：累计收入必须是 40000（1 月 20000 + 2 月 20000），累计减除 10000（2 个月）。
        // 如果 likeLeft 用反，累计收入会停在 20000（只取本月），这里用 40000 验证正确累加。
        FmsSalaryCalculator.CumulativeTaxResult feb = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(40000), BigDecimal.valueOf(10000),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, jan.taxAmount);
        // 应纳税所得额 = 40000 - 10000 = 30000（仍在第一档内）；30000 × 3% = 900.00
        assertEquals(new BigDecimal("30000"), feb.cumulativeTaxableIncome);
        assertEquals(new BigDecimal("900.00"), feb.cumulativeTaxPayable);
        // 本月应预扣 = 累计应纳 900.00 - 累计已预缴 450.00 = 450.00
        assertEquals(new BigDecimal("450.00"), feb.taxAmount);
    }

    @Test
    void testCalcCumulativeTax_crossBracket_inSecondMonth() {
        // 1 月应纳税所得额已经很高（35000，接近第一档上限 36000），
        // 2 月继续累加后应纳税所得额跨入第二档（10%），验证跨档结果也正确。
        FmsSalaryCalculator.CumulativeTaxResult jan = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(40000), BigDecimal.valueOf(5000),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        // 应纳税所得额 = 35000（第一档内）：35000 × 3% = 1050.00
        assertEquals(new BigDecimal("35000"), jan.cumulativeTaxableIncome);
        assertEquals(new BigDecimal("1050.00"), jan.cumulativeTaxPayable);

        FmsSalaryCalculator.CumulativeTaxResult feb = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(80000), BigDecimal.valueOf(10000),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, jan.taxAmount);
        // 应纳税所得额 = 70000（跨入第二档 36000~144000）：70000 × 10% - 2520 = 4480.00
        assertEquals(new BigDecimal("70000"), feb.cumulativeTaxableIncome);
        assertEquals(new BigDecimal("4480.00"), feb.cumulativeTaxPayable);
        // 本月应预扣 = 4480.00 - 1050.00 = 3430.00
        assertEquals(new BigDecimal("3430.00"), feb.taxAmount);
    }

    @Test
    void testCalcCumulativeTax_withSpecialAndAdditionalDeduction() {
        // 验证专项扣除（三险一金）和专项附加扣除都生效：
        // 累计收入 30000，累计减除 5000，累计专项扣除 3000，累计专项附加扣除 2000。
        // 应纳税所得额 = 30000 - 5000 - 3000 - 2000 = 20000；20000 × 3% = 600.00
        FmsSalaryCalculator.CumulativeTaxResult r = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(30000), BigDecimal.valueOf(5000),
                BigDecimal.valueOf(3000), BigDecimal.valueOf(2000), BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(new BigDecimal("20000"), r.cumulativeTaxableIncome);
        assertEquals(new BigDecimal("600.00"), r.cumulativeTaxPayable);
        assertEquals(new BigDecimal("600.00"), r.taxAmount);
    }

    @Test
    void testCalcCumulativeTax_taxAmountNeverNegative() {
        // 本月收入为 0（比如请假），但累计已预缴税额仍停留在上月水平，
        // 累计应纳税额不会减少，本月应预扣应为 0，而不是负数。
        FmsSalaryCalculator.CumulativeTaxResult r = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(15000), BigDecimal.valueOf(5000),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.valueOf(500));
        // 应纳税所得额 = 10000；10000 × 3% = 300.00；300.00 - 500(已预缴) = -200 -> 取 0
        assertEquals(new BigDecimal("300.00"), r.cumulativeTaxPayable);
        assertEquals(BigDecimal.ZERO, r.taxAmount);
    }

    @Test
    void testCalcCumulativeTax_nullInputsTreatedAsZero() {
        // 所有扣除项传 null，应等同于传 0，不应抛异常。
        FmsSalaryCalculator.CumulativeTaxResult r = FmsSalaryCalculator.calcCumulativeTax(
                BigDecimal.valueOf(10000), null, null, null, null, null);
        assertEquals(new BigDecimal("10000"), r.cumulativeTaxableIncome);
        assertEquals(new BigDecimal("300.00"), r.cumulativeTaxPayable);
        assertEquals(new BigDecimal("300.00"), r.taxAmount);
    }

}
