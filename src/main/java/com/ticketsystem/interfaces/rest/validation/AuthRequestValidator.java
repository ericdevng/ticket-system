package com.ticketsystem.interfaces.rest.validation;

import com.ticketsystem.domain.exception.ValidationFailureException;
import com.ticketsystem.domain.model.Role;
import com.ticketsystem.domain.port.in.RegisterCommand;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.domain.port.out.UserRepository;
import com.ticketsystem.interfaces.rest.dto.LoginRequest;
import com.ticketsystem.interfaces.rest.dto.RegisterRequest;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Replica las reglas y los mensajes en español de los FormRequest de Laravel
 * para que la SPA reciba exactamente los mismos errores.
 */
@Component
public class AuthRequestValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+$");

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;

    public AuthRequestValidator(UserRepository userRepository, DepartmentRepository departmentRepository) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
    }

    public RegisterCommand validateRegister(RegisterRequest request) {
        Map<String, List<String>> errors = new LinkedHashMap<>();

        String name = trim(request.name());
        String email = trim(request.email());
        String password = request.password();

        validateName(name, errors);
        validateEmail(email, errors, true);
        validatePassword(password, request.passwordConfirmation(), errors);
        validateRole(trim(request.role()), errors);
        validateDepartment(request.departmentId(), errors);

        if (!errors.isEmpty()) {
            throw new ValidationFailureException(errors);
        }

        Role role = Optional.ofNullable(trim(request.role()))
                .flatMap(Role::fromCode)
                .orElse(null);

        return new RegisterCommand(name, email, password, role, request.departmentId());
    }

    public void validateLogin(LoginRequest request) {
        Map<String, List<String>> errors = new LinkedHashMap<>();
        String email = trim(request.email());

        if (isBlank(email)) {
            add(errors, "email", required("email"));
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            add(errors, "email", email("email"));
        }

        if (request.password() == null || request.password().isEmpty()) {
            add(errors, "password", required("password"));
        }

        if (!errors.isEmpty()) {
            throw new ValidationFailureException(errors);
        }
    }

    private void validateName(String name, Map<String, List<String>> errors) {
        if (isBlank(name)) {
            add(errors, "name", required("name"));
        } else if (length(name) > 255) {
            add(errors, "name", max("name", 255));
        }
    }

    private void validateEmail(String email, Map<String, List<String>> errors, boolean unique) {
        if (isBlank(email)) {
            add(errors, "email", required("email"));
            return;
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            add(errors, "email", email("email"));
        }
        if (length(email) > 255) {
            add(errors, "email", max("email", 255));
        }
        if (unique && userRepository.existsByEmail(email)) {
            add(errors, "email", unique("email"));
        }
    }

    private void validatePassword(String password, String confirmation, Map<String, List<String>> errors) {
        if (password == null || password.isEmpty()) {
            add(errors, "password", required("password"));
        } else if (length(password) < 8) {
            add(errors, "password", min("password", 8));
        }
        if (!Objects.equals(password, confirmation)) {
            add(errors, "password", confirmed("password"));
        }
    }

    private void validateRole(String role, Map<String, List<String>> errors) {
        if (role != null && Role.fromCode(role).isEmpty()) {
            add(errors, "role", invalidSelection("role"));
        }
    }

    private void validateDepartment(Long departmentId, Map<String, List<String>> errors) {
        if (departmentId == null) {
            add(errors, "department_id", required("department_id"));
        } else if (!departmentRepository.existsById(departmentId)) {
            add(errors, "department_id", invalidSelection("department_id"));
        }
    }

    private void add(Map<String, List<String>> errors, String field, String message) {
        errors.computeIfAbsent(field, key -> new java.util.ArrayList<>()).add(message);
    }

    private String required(String field) {
        return "El campo " + attribute(field) + " es obligatorio.";
    }

    private String email(String field) {
        return "El campo " + attribute(field) + " debe ser una dirección de correo válida.";
    }

    private String max(String field, int max) {
        return "El campo " + attribute(field) + " no debe exceder los " + max + " caracteres.";
    }

    private String min(String field, int min) {
        return "El campo " + attribute(field) + " debe tener al menos " + min + " caracteres.";
    }

    private String unique(String field) {
        return "El valor de " + attribute(field) + " ya está en uso.";
    }

    private String invalidSelection(String field) {
        return "El valor seleccionado para " + attribute(field) + " es inválido.";
    }

    private String confirmed(String field) {
        return "La confirmación de " + attribute(field) + " no coincide.";
    }

    private String attribute(String field) {
        return switch (field) {
            case "name" -> "nombre";
            case "email" -> "correo electrónico";
            case "password" -> "contraseña";
            case "role" -> "rol";
            case "department_id" -> "departamento";
            default -> field;
        };
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isEmpty();
    }

    private static int length(String value) {
        return value.codePointCount(0, value.length());
    }
}
