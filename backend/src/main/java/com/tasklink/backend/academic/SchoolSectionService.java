package com.tasklink.backend.academic;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SchoolSectionService {

    private final SchoolSectionRepository sections;

    public SchoolSectionService(SchoolSectionRepository sections) {
        this.sections = sections;
    }

    @Transactional
    public SchoolSection create(int schoolYear, String grade, String name) {
        return create(schoolYear, grade, name, null);
    }

    @Transactional
    public SchoolSection create(int schoolYear, String grade, String name, String period) {
        return sections.saveAndFlush(new SchoolSection(schoolYear, grade, name, period));
    }

    @Transactional(readOnly = true)
    public List<SchoolSection> list() {
        return sections.findAll(
                Sort.by("schoolYear").descending()
                        .and(Sort.by("gradeKey", "nameKey", "period"))
        );
    }
}
