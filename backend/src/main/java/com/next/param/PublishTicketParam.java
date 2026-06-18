package com.next.param;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
// @NotBlank（非空校验）：String 专用，不能为 null/空串/纯空格
import javax.validation.constraints.NotBlank;

/**
 * 发布车票参数对象（PublishTicket = 发布/上线车票）
 *
 * 和 GenerateTicketParam 的区别：
 *   GenerateTicketParam → 生成座位数据（数据库里先造好 train_seat 记录）
 *   PublishTicketParam  → 把已生成的座位公开发布（状态从"草稿变可售"）
 *
 * 发布后，前端就可以搜到这趟车的座位了。未发布的车次不对外展示。
 *
 * 前端 JSON 示例：
 *   {"trainNumber": "G101", "trainSeatIds": "1,2,3,4,5"}
 */
@Getter
@Setter
@ToString
public class PublishTicketParam {

    /** 车次编号，如 "G101"，不能为空 */
    @NotBlank(message = "车次不可以为空")
    private String trainNumber;

    /**
     * 要发布的座位 ID 列表，逗号分隔的字符串
     * 如 "1,2,3,4,5" 表示发布 ID 为 1~5 的座位
     * 使用时调 StringUtil.splitToListInt() 转成 List<Integer>
     */
    @NotBlank(message = "必须选中座位")
    private String trainSeatIds;

}
