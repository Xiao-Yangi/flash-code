package com.xiaoyang.adminservice.config.service.impl;

import com.alibaba.nacos.shaded.com.google.common.collect.Maps;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiaoyang.adminapi.config.domain.dto.*;
import com.xiaoyang.adminapi.config.domain.vo.DictionaryDataVO;
import com.xiaoyang.adminapi.config.domain.vo.DictionaryTypeVO;
import com.xiaoyang.adminservice.config.domain.entity.SysDictionaryData;
import com.xiaoyang.adminservice.config.domain.entity.SysDictionaryType;
import com.xiaoyang.adminservice.config.mapper.SysDictionaryDataMapper;
import com.xiaoyang.adminservice.config.mapper.SysDictionaryTypeMapper;
import com.xiaoyang.adminservice.config.service.ISysDictionaryTypeService;
import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.vo.BasePageVO;
import com.xiaoyang.commondomain.exception.ServiceException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 字典类型表 服务实现类
 * @author xiaoyang
 * @since 2026-08-23
 */
@Service
public class SysDictionaryTypeServiceImpl implements ISysDictionaryTypeService {

    @Autowired
    private SysDictionaryTypeMapper sysDictionaryTypeMapper;

    @Autowired
    private SysDictionaryDataMapper sysDictionaryDataMapper;

    /**
     * 添加字典类型
     * @param dictionaryTypeWriteReqDTO 字典类型
     * @return
     */
    @Override
    public Long addType(DictionaryTypeWriteReqDTO dictionaryTypeWriteReqDTO) {
        LambdaQueryWrapper<SysDictionaryType> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        // select id from sys_dictionary_type where type_key = #{typeKey} or type_key = #{typeKey}
        lambdaQueryWrapper.select(SysDictionaryType::getId).eq(SysDictionaryType::getTypeKey, dictionaryTypeWriteReqDTO.getTypeKey()).or()
                .eq(SysDictionaryType::getTypeKey, dictionaryTypeWriteReqDTO.getTypeKey());
        SysDictionaryType sysDictionaryType = sysDictionaryTypeMapper.selectOne(lambdaQueryWrapper);
        if (sysDictionaryType != null) {
            throw new ServiceException("字典类型已存在");
        }

        // 不存在, 添加数据
        sysDictionaryType = new SysDictionaryType();
        sysDictionaryType.setTypeKey(dictionaryTypeWriteReqDTO.getTypeKey());
        sysDictionaryType.setValue(dictionaryTypeWriteReqDTO.getValue());
        if (StringUtils.isNotBlank(dictionaryTypeWriteReqDTO.getRemark())) {
            // 判断备注是否为空，不为空则赋值
            sysDictionaryType.setRemark(dictionaryTypeWriteReqDTO.getRemark());
        }

        sysDictionaryTypeMapper.insert(sysDictionaryType);

        return sysDictionaryType.getId();
    }

    /**
     * 获取字典类型列表
     * @param dictionaryTypeListReqDTO
     * @return
     */
    @Override
    public BasePageVO<DictionaryTypeVO> getTypeList(DictionaryTypeListReqDTO dictionaryTypeListReqDTO) {
        BasePageVO<DictionaryTypeVO> result = new BasePageVO<>();

        LambdaQueryWrapper<SysDictionaryType> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        if (StringUtils.isNotBlank(dictionaryTypeListReqDTO.getValue())) {
            lambdaQueryWrapper.like(SysDictionaryType::getValue, dictionaryTypeListReqDTO.getValue());
        }

        if (StringUtils.isNotBlank(dictionaryTypeListReqDTO.getTypeKey())) {
            lambdaQueryWrapper.eq(SysDictionaryType::getTypeKey, dictionaryTypeListReqDTO.getTypeKey());
        }

        Page<SysDictionaryType> page = sysDictionaryTypeMapper.selectPage(
                new Page<>(dictionaryTypeListReqDTO.getPageNo().longValue(), dictionaryTypeListReqDTO.getPageSize().longValue()),
                lambdaQueryWrapper);

        // 转换对象
        result.setTotals(Integer.parseInt(String.valueOf(page.getTotal())));
        result.setTotalPages(Integer.parseInt(String.valueOf(page.getPages())));
        // 转换List
        List<DictionaryTypeVO> list = new ArrayList<>();
        for (SysDictionaryType sysDictionaryType : page.getRecords()) {
            DictionaryTypeVO dictionaryTypeVO = new DictionaryTypeVO();
            BeanCopyUtil.copyProperties(sysDictionaryType, dictionaryTypeVO);
            list.add(dictionaryTypeVO);
        }
        result.setList(list);

        return result;
    }

    /**
     * 修改字典类型
     * @param dictionaryTypeWriteReqDTO
     * @return
     */
    @Override
    public Long editType(DictionaryTypeWriteReqDTO dictionaryTypeWriteReqDTO) {
        SysDictionaryType sysDictionaryType = sysDictionaryTypeMapper.selectOne(new LambdaQueryWrapper<SysDictionaryType>()
                        .eq(SysDictionaryType::getTypeKey, dictionaryTypeWriteReqDTO.getTypeKey()));

        if (sysDictionaryType == null) {
            throw new ServiceException("字典类型不存在");
        }

        if (sysDictionaryTypeMapper.selectOne(new LambdaQueryWrapper<SysDictionaryType>()
                .ne(SysDictionaryType::getTypeKey, dictionaryTypeWriteReqDTO.getTypeKey()) // 字典类型键不等于传入的字典类型键
                .eq(SysDictionaryType::getValue, dictionaryTypeWriteReqDTO.getValue())) != null) {
            throw new ServiceException("字典类型名称有已存在");
        }

        // 更新数据
        sysDictionaryType.setValue(dictionaryTypeWriteReqDTO.getValue());
        sysDictionaryType.setRemark(dictionaryTypeWriteReqDTO.getRemark());
        sysDictionaryTypeMapper.updateById(sysDictionaryType);

        return sysDictionaryType.getId();
    }

    /**
     * 添加字典数据
     * 步骤
     * 1. 判断字典类型存不存在 返回结果
     * 2. 字典类型存在时，判断字典数据存不存在 返回结果
     * 3. 字典数据不存在时，添加字典数据 返回结果
     * @param dictionaryDataAddReqDTO
     * @return
     */
    @Override
    public Long addData(DictionaryDataAddReqDTO dictionaryDataAddReqDTO) {
        // 查询字典类型存不存在
        SysDictionaryType sysDictionaryType = sysDictionaryTypeMapper.selectOne(new LambdaQueryWrapper<SysDictionaryType>()
                .eq(SysDictionaryType::getTypeKey, dictionaryDataAddReqDTO.getTypeKey()));
        if (sysDictionaryType == null) {
            throw new ServiceException("字典类型不存在");
        }

        // 查询字典数据存不存在
        SysDictionaryData sysDictionaryData = sysDictionaryDataMapper.selectOne(new LambdaQueryWrapper<SysDictionaryData>()
                .eq(SysDictionaryData::getDataKey, dictionaryDataAddReqDTO.getTypeKey())
                .or()
                .eq(SysDictionaryData::getValue, dictionaryDataAddReqDTO.getValue()));
        if (sysDictionaryData != null) {
            throw new ServiceException("字典数据键或值已存在");
        }

        // 新增数据
        sysDictionaryData = new SysDictionaryData();
        sysDictionaryData.setDataKey(dictionaryDataAddReqDTO.getDataKey());
        sysDictionaryData.setTypeKey(dictionaryDataAddReqDTO.getTypeKey());
        sysDictionaryData.setValue(dictionaryDataAddReqDTO.getValue());
        if (dictionaryDataAddReqDTO.getSort() != null) {
            sysDictionaryData.setSort(dictionaryDataAddReqDTO.getSort());
        }
        if (StringUtils.isNotBlank(dictionaryDataAddReqDTO.getRemark())) {
            sysDictionaryData.setRemark(dictionaryDataAddReqDTO.getRemark());
        }
        sysDictionaryDataMapper.insert(sysDictionaryData);

        return sysDictionaryData.getId();
    }

    /**
     * 获取字典数据列表
     * @param dictionaryDataListReqDTO
     * @return
     */
    @Override
    public BasePageVO<DictionaryDataVO> getDataList(DictionaryDataListReqDTO dictionaryDataListReqDTO) {
        BasePageVO<DictionaryDataVO> result = new BasePageVO<>();

        LambdaQueryWrapper<SysDictionaryData> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(SysDictionaryData::getTypeKey, dictionaryDataListReqDTO.getTypeKey());
        if (StringUtils.isNotBlank(dictionaryDataListReqDTO.getValue())) {
            lambdaQueryWrapper.like(SysDictionaryData::getValue, dictionaryDataListReqDTO.getValue()); // 根据值查询
        }
        lambdaQueryWrapper.orderByAsc(SysDictionaryData::getSort); // 根据排序字段升序排序
        lambdaQueryWrapper.orderByAsc(SysDictionaryData::getId); // 当排序字段相同时 根据id升序排序

        Page<SysDictionaryData> page = sysDictionaryDataMapper.selectPage(new Page<>(dictionaryDataListReqDTO.getPageNo().longValue(),
                dictionaryDataListReqDTO.getPageSize().longValue()), lambdaQueryWrapper);

        result.setTotalPages(Integer.parseInt(String.valueOf(page.getPages()))); // 设置总页数
        result.setTotals(Integer.parseInt(String.valueOf(page.getTotal()))); // 设置总记录数
        result.setList(BeanCopyUtil.copyListProperties(page.getRecords(), DictionaryDataVO::new)); // 设置列表数据
        return result;
    }

    /**
     * 编辑字典数据
     * @param dictionaryDataEditReqDTO
     * @return
     */
    @Override
    public Long editData(DictionaryDataEditReqDTO dictionaryDataEditReqDTO) {
        SysDictionaryData sysDictionaryData = sysDictionaryDataMapper.selectOne(new LambdaQueryWrapper<SysDictionaryData>()
                .eq(SysDictionaryData::getDataKey, dictionaryDataEditReqDTO.getDataKey()));
        if (sysDictionaryData == null) {
            throw new ServiceException("字典数据不存在");
        }

        if (sysDictionaryDataMapper.selectOne(new LambdaQueryWrapper<SysDictionaryData>()
                .ne(SysDictionaryData::getDataKey, dictionaryDataEditReqDTO.getDataKey())
                .eq(SysDictionaryData::getValue, dictionaryDataEditReqDTO.getValue()))
                != null) {
            throw new ServiceException("字典数据键或值已存在");
        }
        sysDictionaryData.setDataKey(dictionaryDataEditReqDTO.getDataKey());
        sysDictionaryData.setValue(dictionaryDataEditReqDTO.getValue());
        if (dictionaryDataEditReqDTO.getSort() != null) {
            sysDictionaryData.setSort(dictionaryDataEditReqDTO.getSort());
        }
        if (StringUtils.isNotBlank(dictionaryDataEditReqDTO.getRemark())) {
            sysDictionaryData.setRemark(dictionaryDataEditReqDTO.getRemark());
        }
        sysDictionaryDataMapper.updateById(sysDictionaryData);
        return sysDictionaryData.getId();
    }

    /**
     * 根据字典类型键获取字典数据列表
     * @param typeKey
     * @return
     */
    @Override
    public List<DictionaryDataDTO> selectDictDataByType(String typeKey) {
        List<SysDictionaryData> list = sysDictionaryDataMapper.selectList(new LambdaQueryWrapper<SysDictionaryData>()
                .eq(SysDictionaryData::getTypeKey, typeKey));
        List<DictionaryDataDTO> result = BeanCopyUtil.copyListProperties(list, DictionaryDataDTO::new);
        return result;
    }

    /**
     * 根据字典类型键获取字典数据列表
     * @param typeKeys
     * @return
     */
    @Override
    public Map<String, List<DictionaryDataDTO>> selectDictDataByTypes(List<String> typeKeys) {
        List<SysDictionaryData> sysDictionaryData = sysDictionaryDataMapper.selectList(new LambdaQueryWrapper<SysDictionaryData>()
                .in(SysDictionaryData::getTypeKey, typeKeys));
        List<DictionaryDataDTO> result = BeanCopyUtil.copyListProperties(sysDictionaryData, DictionaryDataDTO::new);
        Map<String, List<DictionaryDataDTO>> map = Maps.newHashMap();

        for (DictionaryDataDTO dictionaryDataDTO : result) {
            List<DictionaryDataDTO> value;
            if (map.get(dictionaryDataDTO.getTypeKey()) == null) {
                // key不存在
                value = new ArrayList<>();
                value.add(dictionaryDataDTO);
                map.put(dictionaryDataDTO.getTypeKey(), value);
            } else {
                // key存在
                value = map.get(dictionaryDataDTO.getTypeKey());
                value.add(dictionaryDataDTO);
            }
        }
        return map;
    }

    /**
     * 根据数据键获取字典数据
     * @param dataKey
     * @return
     */
    @Override
    public DictionaryDataDTO selectDictDataByKey(String dataKey) {
        SysDictionaryData sysDictionaryData = sysDictionaryDataMapper.selectOne(new LambdaQueryWrapper<SysDictionaryData>()
                .eq(SysDictionaryData::getDataKey, dataKey));
        if (null == sysDictionaryData) {
            return null;
        }
        DictionaryDataDTO result = new DictionaryDataDTO();
        BeanCopyUtil.copyProperties(sysDictionaryData, result);

        return result;
    }

    /**
     * 根据数据键列表获取字典数据列表
     * @param dataKeys
     * @return
     */
    @Override
    public List<DictionaryDataDTO> selectDictDataByKeys(List<String> dataKeys) {
        List<SysDictionaryData> sysDictionaryData = sysDictionaryDataMapper.selectList(new LambdaQueryWrapper<SysDictionaryData>()
                .in(SysDictionaryData::getDataKey, dataKeys));
        List<DictionaryDataDTO> result = BeanCopyUtil.copyListProperties(sysDictionaryData, DictionaryDataDTO::new);
        return result;
    }
}
