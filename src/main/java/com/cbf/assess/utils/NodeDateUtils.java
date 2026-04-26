package com.cbf.assess.utils;


import com.cbf.assess.dto.dataretrieval.NodeDateDto;
import com.cbf.assess.enums.BussinessTypeEnum;

/**
 * @author zyy
 * @date 2023/12/22
 */
public class NodeDateUtils {

    /**
     * 根据考核年月获取考核周期范围
     */
    public static NodeDateDto getNodeDateDto(Integer assessYear, Integer assessMonth, Integer businessType) {
        NodeDateDto nodeDateDto = new NodeDateDto();
        if (BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCodeInt().equals(businessType)
                || BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCodeInt().equals(businessType)) {
            nodeDateDto.setStartTime(assessYear + "-" + String.format("%02d", assessMonth) + "-" + "01 00:00:00");
            nodeDateDto.setEndTime(assessYear + "-" + String.format("%02d", assessMonth) + "-" + "31 23:59:59");
        } else if (BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCodeInt().equals(businessType)) {
            nodeDateDto.setStartTime(assessYear + "-" + String.format("%02d", assessMonth) + "-" + "02 00:00:00");
            if (assessMonth == 12) {
                assessYear = assessYear + 1;
                assessMonth = 1;
            } else {
                assessMonth = assessMonth + 1;
            }
            nodeDateDto.setEndTime(assessYear + "-" + String.format("%02d", assessMonth) + "-" + "01 23:59:59");
        }
        return nodeDateDto;
    }

    /**
     * 根据考核月获得考核范围   用户中心
     */
    public static NodeDateDto getNodeDateDto(Integer assessYear, Integer assessMonth) {
        NodeDateDto nodeDateDto = new NodeDateDto();
        nodeDateDto.setStartTime(assessYear + "-" + String.format("%02d", assessMonth) + "-" + "01");
        nodeDateDto.setEndTime(assessYear + "-" + String.format("%02d", assessMonth+ 1)  + "-" + "01");
        return nodeDateDto;
    }


}
