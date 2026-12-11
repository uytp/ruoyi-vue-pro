package com.tycw.module.fms.dal.mysql.ledger;

import com.tycw.module.fms.enums.voucher.FmsVoucherStatusEnum;
import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.MPJLambdaWrapperX;
import com.tycw.module.fms.controller.admin.ledger.vo.FmsLedgerEntryVO;
import com.tycw.module.fms.dal.dataobject.config.FmsVoucherWordDO;
import com.tycw.module.fms.dal.dataobject.voucher.FmsVoucherDO;
import com.tycw.module.fms.dal.dataobject.voucher.FmsVoucherEntryDO;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * FMS 账簿查询 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsLedgerQueryMapper extends BaseMapperX<FmsVoucherEntryDO> {

    default List<FmsLedgerEntryVO> selectEntryListBeforeTime(Long accountSetId, LocalDateTime endTime) {
        return selectJoinList(FmsLedgerEntryVO.class,
                new MPJLambdaWrapperX<FmsVoucherEntryDO>()
                        .selectAs(FmsVoucherEntryDO::getId, FmsLedgerEntryVO::getEntryId)
                        .selectAs(FmsVoucherEntryDO::getVoucherId, FmsLedgerEntryVO::getVoucherId)
                        .selectAs(FmsVoucherEntryDO::getSubjectId, FmsLedgerEntryVO::getSubjectId)
                        .selectAs(FmsVoucherDO::getVoucherTime, FmsLedgerEntryVO::getVoucherTime)
                        .selectAs(FmsVoucherDO::getVoucherNumber, FmsLedgerEntryVO::getVoucherNumber)
                        .selectAs(FmsVoucherWordDO::getName, FmsLedgerEntryVO::getVoucherWordName)
                        .selectAs(FmsVoucherEntryDO::getDigest, FmsLedgerEntryVO::getDigest)
                        .selectAs(FmsVoucherEntryDO::getDebitAmount, FmsLedgerEntryVO::getDebitAmount)
                        .selectAs(FmsVoucherEntryDO::getCreditAmount, FmsLedgerEntryVO::getCreditAmount)
                        .selectAs(FmsVoucherEntryDO::getQuantity, FmsLedgerEntryVO::getQuantity)
                        .selectAs(FmsVoucherEntryDO::getUnitPrice, FmsLedgerEntryVO::getUnitPrice)
                        .selectAs(FmsVoucherEntryDO::getSort, FmsLedgerEntryVO::getSort)
                        .selectAs(FmsVoucherEntryDO::getAssistCombinationId,
                                FmsLedgerEntryVO::getAssistCombinationId)
                        .selectAs(FmsVoucherEntryDO::getAuxiliaries, FmsLedgerEntryVO::getAuxiliaries)
                        .selectAs(FmsVoucherEntryDO::getCurrencyId, FmsLedgerEntryVO::getCurrencyId)
                        .selectAs(FmsVoucherEntryDO::getExchangeRate, FmsLedgerEntryVO::getExchangeRate)
                        .selectAs(FmsVoucherEntryDO::getOriginalAmount, FmsLedgerEntryVO::getOriginalAmount)
                        .eq(FmsVoucherEntryDO::getAccountSetId, accountSetId)
                        .lt(FmsVoucherDO::getVoucherTime, endTime)
                        .ne(FmsVoucherDO::getStatus, FmsVoucherStatusEnum.VOIDED.getStatus())
                        .innerJoin(FmsVoucherDO.class, FmsVoucherDO::getId,
                                FmsVoucherEntryDO::getVoucherId)
                        .leftJoin(FmsVoucherWordDO.class, FmsVoucherWordDO::getId,
                                FmsVoucherDO::getVoucherWordId)
                        .orderByAsc(FmsVoucherDO::getVoucherTime)
                        .orderByAsc(FmsVoucherDO::getVoucherNumber)
                        .orderByAsc(FmsVoucherDO::getId)
                        .orderByAsc(FmsVoucherEntryDO::getSort)
                        .orderByAsc(FmsVoucherEntryDO::getId));
    }

}
