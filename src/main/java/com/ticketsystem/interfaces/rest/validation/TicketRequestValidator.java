package com.ticketsystem.interfaces.rest.validation;

import tools.jackson.databind.JsonNode;
import com.ticketsystem.domain.exception.ValidationFailureException;
import com.ticketsystem.domain.model.TicketStatus;
import com.ticketsystem.domain.port.in.CreateTicketCommand;
import com.ticketsystem.domain.port.in.UpdateTicketCommand;
import com.ticketsystem.domain.port.out.CategoryRepository;
import com.ticketsystem.domain.port.out.DepartmentRepository;
import com.ticketsystem.domain.port.out.UserRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validación manual de las peticiones de tickets. Reproduce las reglas de los
 * FormRequest de Laravel y sus mensajes en español, ejecutándose antes del
 * servicio para que un error de validación gane al 403 de rol, igual que en el
 * backend original.
 */
@Component
public class TicketRequestValidator {

    private static final int SUBJECT_MAX_LENGTH = 255;
    private static final List<String> STATUSES = List.of(
            TicketStatus.WAITING.code(),
            TicketStatus.IN_PROGRESS.code(),
            TicketStatus.FINISHED.code(),
            TicketStatus.CLOSED.code()
    );

    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public TicketRequestValidator(
            DepartmentRepository departmentRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    public CreateTicketCommand validateCreate(JsonNode body) {
        Map<String, List<String>> errors = new LinkedHashMap<>();

        Long departmentId = requiredInteger(body, "department_id", errors);
        if (departmentId != null && !departmentRepository.existsById(departmentId)) {
            add(errors, "department_id", exists("department_id"));
        }

        Long categoryId = requiredInteger(body, "category_id", errors);
        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            add(errors, "category_id", exists("category_id"));
        }

        String subject = requiredString(body, "subject", SUBJECT_MAX_LENGTH, errors);
        String description = requiredString(body, "description", null, errors);
        Integer priority = optionalPriority(body, errors);

        failIfNeeded(errors);

        return new CreateTicketCommand(
                departmentId,
                categoryId,
                subject,
                description,
                priority == null ? 1 : priority
        );
    }

    public UpdateTicketCommand validateUpdate(JsonNode body) {
        Map<String, List<String>> errors = new LinkedHashMap<>();

        Long departmentId = optionalUpdateInteger(body, "department_id", errors);
        if (departmentId != null && !departmentRepository.existsById(departmentId)) {
            add(errors, "department_id", exists("department_id"));
        }

        Long categoryId = optionalUpdateInteger(body, "category_id", errors);
        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            add(errors, "category_id", exists("category_id"));
        }

        String subject = optionalUpdateString(body, "subject", SUBJECT_MAX_LENGTH, errors);
        String description = optionalUpdateString(body, "description", null, errors);
        Integer priority = optionalUpdatePriority(body, errors);

        failIfNeeded(errors);

        return new UpdateTicketCommand(departmentId, categoryId, subject, description, priority);
    }

    public Long validateAssign(JsonNode body) {
        Map<String, List<String>> errors = new LinkedHashMap<>();

        JsonNode node = body == null ? null : body.get("assigned_agent_id");
        Long agentId = null;

        if (!isNullOrEmpty(node)) {
            agentId = asLong(node);
            if (agentId == null) {
                add(errors, "assigned_agent_id", integer("assigned_agent_id"));
            } else if (!userRepository.existsById(agentId)) {
                add(errors, "assigned_agent_id", exists("assigned_agent_id"));
            }
        }

        failIfNeeded(errors);
        return agentId;
    }

    public TicketStatus validateChangeStatus(JsonNode body) {
        Map<String, List<String>> errors = new LinkedHashMap<>();

        JsonNode node = body == null ? null : body.get("status");
        TicketStatus status = null;

        if (isNullOrEmpty(node)) {
            add(errors, "status", required("status"));
        } else if (!node.isTextual() || !STATUSES.contains(node.asText())) {
            add(errors, "status", in("status"));
        } else {
            status = TicketStatus.fromCode(node.asText())
                    .orElseThrow(() -> new IllegalStateException("Estado validado desconocido: " + node.asText()));
        }

        failIfNeeded(errors);
        return status;
    }

    private Long requiredInteger(JsonNode body, String field, Map<String, List<String>> errors) {
        JsonNode node = body == null ? null : body.get(field);

        if (isNullOrEmpty(node)) {
            add(errors, field, required(field));
            return null;
        }

        Long value = asLong(node);
        if (value == null) {
            add(errors, field, integer(field));
        }
        return value;
    }

    private Long optionalUpdateInteger(JsonNode body, String field, Map<String, List<String>> errors) {
        if (body == null || !body.has(field)) {
            return null;
        }

        JsonNode node = body.get(field);
        Long value = asLong(node);
        if (value == null) {
            add(errors, field, integer(field));
        }
        return value;
    }

    private String requiredString(
            JsonNode body,
            String field,
            Integer maxLength,
            Map<String, List<String>> errors
    ) {
        JsonNode node = body == null ? null : body.get(field);

        if (isNullOrEmpty(node)) {
            add(errors, field, required(field));
            return null;
        }

        if (!node.isTextual()) {
            add(errors, field, string(field));
            return null;
        }

        String value = node.asText().trim();
        if (value.isEmpty()) {
            add(errors, field, required(field));
            return null;
        }

        if (maxLength != null && value.codePointCount(0, value.length()) > maxLength) {
            add(errors, field, max(field, maxLength));
            return null;
        }

        return value;
    }

    private String optionalUpdateString(
            JsonNode body,
            String field,
            Integer maxLength,
            Map<String, List<String>> errors
    ) {
        if (body == null || !body.has(field)) {
            return null;
        }

        JsonNode node = body.get(field);
        if (node.isNull() || !node.isTextual()) {
            add(errors, field, string(field));
            return null;
        }

        String value = node.asText().trim();
        if (value.isEmpty()) {
            add(errors, field, string(field));
            return null;
        }

        if (maxLength != null && value.codePointCount(0, value.length()) > maxLength) {
            add(errors, field, max(field, maxLength));
            return null;
        }

        return value;
    }

    private Integer optionalPriority(JsonNode body, Map<String, List<String>> errors) {
        JsonNode node = body == null ? null : body.get("priority");
        if (isNullOrEmpty(node)) {
            return null;
        }

        Long value = asLong(node);
        if (value == null) {
            add(errors, "priority", integer("priority"));
            return null;
        }
        if (value < 1 || value > 4) {
            add(errors, "priority", in("priority"));
            return null;
        }
        return value.intValue();
    }

    private Integer optionalUpdatePriority(JsonNode body, Map<String, List<String>> errors) {
        if (body == null || !body.has("priority")) {
            return null;
        }

        JsonNode node = body.get("priority");
        Long value = asLong(node);
        if (value == null) {
            add(errors, "priority", integer("priority"));
            return null;
        }
        if (value < 1 || value > 4) {
            add(errors, "priority", in("priority"));
            return null;
        }
        return value.intValue();
    }

    private static boolean isNullOrEmpty(JsonNode node) {
        return node == null
                || node.isNull()
                || (node.isTextual() && node.asText().trim().isEmpty());
    }

    private static Long asLong(JsonNode node) {
        if (node == null) {
            return null;
        }
        if (node.isIntegralNumber()) {
            return node.canConvertToLong() ? node.longValue() : null;
        }
        if (node.isTextual()) {
            String text = node.asText().trim();
            if (text.isEmpty()) {
                return null;
            }
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException exception) {
                return null;
            }
        }
        return null;
    }

    private static void failIfNeeded(Map<String, List<String>> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationFailureException(errors);
        }
    }

    private void add(Map<String, List<String>> errors, String field, String message) {
        errors.computeIfAbsent(field, key -> new ArrayList<>()).add(message);
    }

    private String required(String field) {
        return "El campo " + attribute(field) + " es obligatorio.";
    }

    private String string(String field) {
        return "El campo " + attribute(field) + " debe ser una cadena de texto.";
    }

    private String max(String field, int max) {
        return "El campo " + attribute(field) + " no debe exceder los " + max + " caracteres.";
    }

    private String integer(String field) {
        return "El campo " + attribute(field) + " debe ser un número entero.";
    }

    private String exists(String field) {
        return "El valor seleccionado para " + attribute(field) + " es inválido.";
    }

    private String in(String field) {
        return "El valor seleccionado para " + attribute(field) + " es inválido.";
    }

    private static String attribute(String field) {
        return switch (field) {
            case "department_id" -> "departamento";
            case "category_id" -> "categoría";
            case "subject" -> "asunto";
            case "description" -> "descripción";
            case "priority" -> "prioridad";
            case "assigned_agent_id" -> "agente asignado";
            case "status" -> "estado";
            default -> field;
        };
    }
}
