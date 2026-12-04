package com.techlab.exception;

import java.io.Serial;

public class EmailYaRegistradoException extends ConflictoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public EmailYaRegistradoException(String email) {
        super("Ya existe un usuario registrado con el email " + email);
    }
}
