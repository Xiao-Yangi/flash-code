package com.xiaoyang.adminservice.config.service;

import com.xiaoyang.adminapi.config.domain.dto.*;
import com.xiaoyang.adminapi.config.domain.vo.DictionaryDataVO;
import com.xiaoyang.adminapi.config.domain.vo.DictionaryTypeVO;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;

import java.util.List;
import java.util.Map;

/**
 * 字典类型表 服务类
 * @author xiaoyang
 * @since 2026-08-23
 */
public interface ISysDictionaryTypeService {

    /**
     * 添加字典类型
     * @param dictionaryTypeWriteReqDTO 字典类型
     * @return Long
     */
    Long addType(DictionaryTypeWriteReqDTO dictionaryTypeWriteReqDTO);

    /**
     * 获取字典类型列表
     * @param dictionaryTypeListReqDTO
     * @return
     */
    BasePageVO<DictionaryTypeVO> getTypeList(DictionaryTypeListReqDTO dictionaryTypeListReqDTO);

    /**
     * 编辑字典类型
     * @param dictionaryTypeWriteReqDTO
     * @return
     */
    Long editType(DictionaryTypeWriteReqDTO dictionaryTypeWriteReqDTO);

    /**
     * 添加字典数据
     * @param dictionaryDataAddReqDTO
     * @return
     */
    Long addData(DictionaryDataAddReqDTO dictionaryDataAddReqDTO);

    /**
     * 获取字典数据列表
     * @param dictionaryDataListReqDTO
     * @return
     */
    BasePageVO<DictionaryDataVO> getDataList(DictionaryDataListReqDTO dictionaryDataListReqDTO);

    /**
     * 编辑字典数据
     * @param dictionaryDataEditReqDTO
     * @return
     */
    Long editData(DictionaryDataEditReqDTO dictionaryDataEditReqDTO);

    /**
     * 根据类型查询字典数据列表
     * @param typeKey
     * @return
     */
    List<DictionaryDataDTO> selectDictDataByType(String typeKey);

    /**
     * 根据类型列表查询字典数据列表
     * @param typeKeys
     * @return
     */
    Map<String, List<DictionaryDataDTO>> selectDictDataByTypes(List<String> typeKeys);

    /**
     * 根据数据键获取字典数据
     * @param dataKey
     * @return
     */
    DictionaryDataDTO selectDictDataByKey(String dataKey);

    /**
     * 根据多个数据键获取多个字典数据
     * @param dataKeys
     * @return
     */
    List<DictionaryDataDTO> selectDictDataByKeys(List<String> dataKeys);
}
