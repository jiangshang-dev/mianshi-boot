package org.jeecg.modules.mianshi.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.api.IResumeContextProvider;
import org.jeecg.modules.mianshi.entity.CoResume;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResumeContextProvider implements IResumeContextProvider {

    private final CoResumeService resumeService;

    @Override
    public ResumeContext findCurrent(String userId) {
        CoResume resume = resumeService.getCurrent(userId);
        if (resume == null) {
            return null;
        }
        return new ResumeContext(
                resume.getId(),
                resume.getFileName(),
                resume.getTextPreview(),
                StringUtils.isNotBlank(resume.getTextContent()) ? resume.getTextContent() : resume.getTextPreview()
        );
    }
}
