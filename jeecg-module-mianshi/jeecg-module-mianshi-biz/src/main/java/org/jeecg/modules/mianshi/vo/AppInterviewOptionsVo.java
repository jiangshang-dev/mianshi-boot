package org.jeecg.modules.mianshi.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AppInterviewOptionsVo {
    private List<AppInterviewOptionItem> roles = new ArrayList<>();
    private List<AppInterviewOptionItem> levels = new ArrayList<>();
    private List<AppInterviewOptionItem> difficulties = new ArrayList<>();
}
