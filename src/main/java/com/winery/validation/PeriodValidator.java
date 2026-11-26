package com.winery.validation;

import com.winery.dto.ReportFilterDto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PeriodValidator implements ConstraintValidator<ValidPeriod, ReportFilterDto> {

    @Override
    public boolean isValid(ReportFilterDto filter, ConstraintValidatorContext context) {
        if (filter.getFrom() == null || filter.getTo() == null) {
            return true;
        }
        return !filter.getFrom().isAfter(filter.getTo());
    }
}
