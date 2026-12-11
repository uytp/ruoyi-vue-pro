package com.tycw.module.fms.dal.mysql.tax;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.tax.FmsInvoiceDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 发票台账 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsInvoiceMapper extends BaseMapperX<FmsInvoiceDO> {

    default List<FmsInvoiceDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsInvoiceDO>()
                .eq(FmsInvoiceDO::getAccountSetId, accountSetId)
                .orderByDesc(FmsInvoiceDO::getInvoiceDate)
                .orderByDesc(FmsInvoiceDO::getId));
    }

    default FmsInvoiceDO selectByUnique(Long accountSetId, Integer direction, String invoiceCode, String invoiceNo) {
        return selectOne(new LambdaQueryWrapperX<FmsInvoiceDO>()
                .eq(FmsInvoiceDO::getAccountSetId, accountSetId)
                .eq(FmsInvoiceDO::getDirection, direction)
                .eq(FmsInvoiceDO::getInvoiceCode, invoiceCode)
                .eq(FmsInvoiceDO::getInvoiceNo, invoiceNo));
    }

}
