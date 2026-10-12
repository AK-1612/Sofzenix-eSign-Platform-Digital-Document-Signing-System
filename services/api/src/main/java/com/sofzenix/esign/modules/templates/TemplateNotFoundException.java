package com.sofzenix.esign.modules.templates;

public class TemplateNotFoundException extends RuntimeException {

    public TemplateNotFoundException() {
        super("Template not found");
    }
}
