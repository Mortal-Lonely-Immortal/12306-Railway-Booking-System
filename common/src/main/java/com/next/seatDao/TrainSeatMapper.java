package com.next.seatDao;

import com.next.model.TrainSeat;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TrainSeatMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TrainSeat record);

    int insertSelective(TrainSeat record);

    TrainSeat selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TrainSeat record);

    int updateByPrimaryKey(TrainSeat record);

    void batchInsert(@Param("list") List<TrainSeat> list);

    List<TrainSeat> searchList(@Param("trainNumberId") int trainNumberId, @Param("ticket") String ticket,
                               @Param("status") Integer status, @Param("carriageNum") Integer carriageNum,
                               @Param("rowNum") Integer rowNum, @Param("seatNum") Integer seatNum,
                               @Param("offset") int offset, @Param("pageSize") int pageSize);

    int count(@Param("trainNumberId") int trainNumberId, @Param("ticket") String ticket,
              @Param("status") Integer status, @Param("carriageNum") Integer carriageNum,
              @Param("rowNum") Integer rowNum, @Param("seatNum") Integer seatNum);

    List<TrainSeat> countList(@Param("trainNumberId") int trainNumberId, @Param("ticket") String ticket,
                              @Param("status") Integer status, @Param("carriageNum") Integer carriageNum,
                              @Param("rowNum") Integer rowNum, @Param("seatNum") Integer seatNum);

    int batchPublish(@Param("trainNumberId") int trainNumberId, @Param("trainSeatIdList") List<Long> trainSeatIdList);

    List<TrainSeat> getToPlaceSeatList(@Param("trainNumberId") Integer trainNumberId,
                                       @Param("carriageNum") Integer carriageNum,
                                       @Param("rowNum") Integer rowNum, @Param("seatNum") Integer seatNum,
                                       @Param("fromStationIdList") List<Integer> fromStationIdList, @Param("ticket") String ticket);

    int batchPlace(@Param("trainNumberId") int trainNumberId, @Param("idList") List<Long> idList,
                   @Param("travellerId") long travellerId, @Param("userId") long userId);

    int batchRollbackPlace(@Param("trainSeat") TrainSeat trainSeat, @Param("fromStationIdList") List<Integer> fromStationIdList);

    int cancelSeat(@Param("trainNumberId") Integer trainNumberId, @Param("ticket") String ticket,
                   @Param("carriageNumber") Integer carriageNumber, @Param("rowNumber") Integer rowNumber,
                   @Param("seatNumber") Integer seatNumber, @Param("userId") Long userId,
                   @Param("travellerId") Long travellerId);
}
