package com.tycw.module.system.api.dict;

import com.tycw.framework.common.util.object.BeanUtils;
import com.tycw.framework.common.biz.system.dict.dto.DictDataRespDTO;
import com.tycw.module.system.dal.dataobject.dict.DictDataDO;
import com.tycw.module.system.service.dict.DictDataService;
import com.tycw.module.system.service.dict.DictTypeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

import static com.tycw.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.tycw.module.system.enums.ErrorCodeConstants.DICT_TYPE_NOT_EXISTS;

/**
 * 字典数据 API 实现类
 *
 * @author 通用财务
 */
@Service
public class DictDataApiImpl implements DictDataApi {

    @Resource
    private DictDataService dictDataService;
    @Resource
    private DictTypeService dictTypeService;

    @Override
    public void validateDictDataList(String dictType, Collection<String> values) {
        dictDataService.validateDictDataList(dictType, values);
    }

    @Override
    public List<DictDataRespDTO> getDictDataList(String dictType) {
        List<DictDataDO> list = dictDataService.getDictDataListByDictType(dictType);
        return BeanUtils.toBean(list, DictDataRespDTO.class);
    }

    @Override
    public void validateDictTypeExists(String dictType) {
        if (dictTypeService.getDictType(dictType) == null) {
            throw exception(DICT_TYPE_NOT_EXISTS);
        }
    }

}
