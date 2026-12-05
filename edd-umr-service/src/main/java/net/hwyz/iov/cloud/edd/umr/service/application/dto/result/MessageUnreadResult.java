package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * APP 未读数结果（总数 = 各分类之和）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageUnreadResult {

    private long total;
    private List<MessageUnreadCategoryResult> categories;

}
