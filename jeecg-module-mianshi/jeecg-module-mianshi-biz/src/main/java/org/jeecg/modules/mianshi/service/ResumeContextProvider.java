package org.jeecg.modules.mianshi.service;

import lombok.RequiredArgsConstructor;
import org.jeecg.modules.ai.api.IResumeContextProvider;
import org.jeecg.modules.mianshi.entity.CoResume;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResumeContextProvider implements IResumeContextProvider {

    private final CoResumeService resumeService;

    @Override
    public ResumeContext findCurrent(String userId) {
        CoResume resume = resumeService.ensureParsed(userId);
        if (resume == null) {
            return null;
        }
        String content = resume.getTextContent();
        if (!ResumeTextExtractor.parsed(content)) {
            content = "";
        }
        return new ResumeContext(
                resume.getId(),
                resume.getFileName(),
                resume.getTextPreview(),
                content
        );
    }
}
