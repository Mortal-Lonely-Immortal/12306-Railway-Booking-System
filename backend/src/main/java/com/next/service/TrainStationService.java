package com.next.service;

import com.next.dao.TrainStationMapper;
import com.next.exception.BusinessException;
import com.next.model.TrainStation;
import com.next.param.TrainStationParam;
import com.next.util.BeanValidator;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 车站 Service（Station = 车站）
 *
 * 负责 train_station 表的增删改查。
 * 每个车站属于某个城市（cityId 外键关联 train_city 表）。
 */
@Service
public class TrainStationService {

    @Resource
    private TrainStationMapper trainStationMapper;

    public Integer getCityIdByStationId(Integer stationId) {
        return trainStationMapper.getCityIdByStationId(stationId);
    }

    public List<TrainStation> getAll() {
        return trainStationMapper.getAll();
    }

    public void save(TrainStationParam param) {
        BeanValidator.check(param);
        TrainStation station = TrainStation.builder()
            .name(param.getName())
            .cityId(param.getCityId())
            .build();
        trainStationMapper.insertSelective(station);
    }

    public void update(TrainStationParam param) {
        BeanValidator.check(param);
        TrainStation before = trainStationMapper.selectByPrimaryKey(param.getId());
        if (before == null) {
            throw new BusinessException("待更新的车站不存在");
        }
        TrainStation station = TrainStation.builder()
            .id(param.getId())
            .name(param.getName())
            .cityId(param.getCityId())
            .build();
        trainStationMapper.updateByPrimaryKeySelective(station);
    }

    public void delete(Integer id) {
        TrainStation before = trainStationMapper.selectByPrimaryKey(id);
        if (before == null) {
            throw new BusinessException("待删除的车站不存在");
        }
        trainStationMapper.deleteByPrimaryKey(id);
    }

}
