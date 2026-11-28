package cn.iocoder.yudao.module.fms.service.salary;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 工资、五险一金、个人所得税（累计预扣法）的纯计算，不访问数据库，方便单独验证
 *
 * 个税规则（居民个人工资薪金所得，累计预扣法，参考《个人所得税扣缴申报管理办法（试行）》）：
 * 1. 累计预扣预缴应纳税所得额 = 累计收入额 - 累计减除费用（5000 × 自然月数） - 累计专项扣除（三险一金个人部分）
 *    - 累计专项附加扣除 - 累计依法确定的其他扣除；
 * 2. 累计应纳税额 = 累计预扣预缴应纳税所得额 × 适用税率 - 速算扣除数（七级累进税率表，见 {@link #TAX_BRACKETS}）；
 * 3. 本月应预扣预缴税额 = 累计应纳税额 - 累计已预扣预缴税额（上月为止）；
 * 4. 入职当月起按自然月累计，每年 1 月重新从 0 开始累计（不同年度不滚动）。
 *
 * @author 芋道源码
 */
public final class FmsSalaryCalculator {

    private FmsSalaryCalculator() {
    }

    /**
     * 年度七级累进预扣率表：{累计应纳税所得额上限（含）, 税率%, 速算扣除数}，按上限从小到大排列，
     * 最后一档上限为 null 表示不封顶（用 BigDecimal 的最大值代替）
     */
    private static final BigDecimal[] BRACKET_UPPER = {
            BigDecimal.valueOf(36000), BigDecimal.valueOf(144000), BigDecimal.valueOf(300000),
            BigDecimal.valueOf(420000), BigDecimal.valueOf(660000), BigDecimal.valueOf(960000),
            new BigDecimal("999999999999")
    };
    private static final BigDecimal[] BRACKET_RATE = {
            BigDecimal.valueOf(3), BigDecimal.valueOf(10), BigDecimal.valueOf(20),
            BigDecimal.valueOf(25), BigDecimal.valueOf(30), BigDecimal.valueOf(35), BigDecimal.valueOf(45)
    };
    private static final BigDecimal[] BRACKET_DEDUCTION = {
            BigDecimal.ZERO, BigDecimal.valueOf(2520), BigDecimal.valueOf(16920),
            BigDecimal.valueOf(31920), BigDecimal.valueOf(52920), BigDecimal.valueOf(85920), BigDecimal.valueOf(181920)
    };

    /** 每月减除费用（起征点） */
    public static final BigDecimal MONTHLY_DEDUCTION = BigDecimal.valueOf(5000);

    /**
     * 金额 × 比例（百分数），四舍五入保留两位
     */
    public static BigDecimal percentOf(BigDecimal amount, BigDecimal ratePercent) {
        if (amount == null || ratePercent == null || ratePercent.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return amount.multiply(ratePercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /**
     * 按累计预扣预缴应纳税所得额，查表算出累计应纳税额（未扣减已预缴部分）
     */
    public static BigDecimal cumulativeTaxPayable(BigDecimal cumulativeTaxableIncome) {
        if (cumulativeTaxableIncome == null || cumulativeTaxableIncome.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        for (int i = 0; i < BRACKET_UPPER.length; i++) {
            if (cumulativeTaxableIncome.compareTo(BRACKET_UPPER[i]) <= 0) {
                return cumulativeTaxableIncome.multiply(BRACKET_RATE[i])
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                        .subtract(BRACKET_DEDUCTION[i]);
            }
        }
        // 理论上不会走到这里（最后一档上限已经是极大值）
        int last = BRACKET_UPPER.length - 1;
        return cumulativeTaxableIncome.multiply(BRACKET_RATE[last])
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                .subtract(BRACKET_DEDUCTION[last]);
    }

    /**
     * 累计预扣法算一个月的个税结果
     */
    public static final class CumulativeTaxResult {
        /** 累计应纳税所得额（可能为负，表示还没达到起征点） */
        public final BigDecimal cumulativeTaxableIncome;
        /** 累计应纳税额（>= 0） */
        public final BigDecimal cumulativeTaxPayable;
        /** 本月应预扣预缴税额 = 累计应纳税额 - 累计已预缴（不会为负，多退机制超出本规则范围，取 0） */
        public final BigDecimal taxAmount;

        CumulativeTaxResult(BigDecimal cumulativeTaxableIncome, BigDecimal cumulativeTaxPayable,
                BigDecimal taxAmount) {
            this.cumulativeTaxableIncome = cumulativeTaxableIncome;
            this.cumulativeTaxPayable = cumulativeTaxPayable;
            this.taxAmount = taxAmount;
        }
    }

    /**
     * @param cumulativeIncome 累计收入额（含本月）
     * @param cumulativeDeduction 累计减除费用（5000 × 累计自然月数）
     * @param cumulativeSpecialDeduction 累计专项扣除（三险一金个人部分，含本月）
     * @param cumulativeAdditionalDeduction 累计专项附加扣除（含本月）
     * @param cumulativeOtherDeduction 累计其他扣除（含本月）
     * @param cumulativeTaxPaid 累计已预扣预缴税额（不含本月，上月末为止）
     */
    public static CumulativeTaxResult calcCumulativeTax(BigDecimal cumulativeIncome, BigDecimal cumulativeDeduction,
            BigDecimal cumulativeSpecialDeduction, BigDecimal cumulativeAdditionalDeduction,
            BigDecimal cumulativeOtherDeduction, BigDecimal cumulativeTaxPaid) {
        BigDecimal taxableIncome = nvl(cumulativeIncome)
                .subtract(nvl(cumulativeDeduction))
                .subtract(nvl(cumulativeSpecialDeduction))
                .subtract(nvl(cumulativeAdditionalDeduction))
                .subtract(nvl(cumulativeOtherDeduction));
        BigDecimal taxPayable = cumulativeTaxPayable(taxableIncome);
        BigDecimal taxAmount = taxPayable.subtract(nvl(cumulativeTaxPaid));
        if (taxAmount.signum() < 0) {
            taxAmount = BigDecimal.ZERO;
        }
        return new CumulativeTaxResult(taxableIncome, taxPayable, taxAmount);
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

}
