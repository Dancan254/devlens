package com.yourjavaguy.devlens.inspect;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;

@Component
public class SpringSourceInspector {

    private static final Logger log = LoggerFactory.getLogger(SpringSourceInspector.class);

    private static final Map<String, String> MAPPING_ANNOTATIONS = Map.of(
            "GetMapping", "GET",
            "PostMapping", "POST",
            "PutMapping", "PUT",
            "DeleteMapping", "DELETE",
            "PatchMapping", "PATCH");

    private static final List<String> CONTROLLER_ANNOTATIONS = List.of("RestController", "Controller");

    private static final java.util.Set<String> WRAPPER_TYPES = java.util.Set.of(
            "ObjectProvider", "ObjectFactory", "Provider", "Optional");

    private static final java.util.Set<String> JDK_TYPES = java.util.Set.of(
            "String", "Integer", "Long", "Double", "Float", "Boolean", "Character", "Byte", "Short",
            "Object", "Number", "BigDecimal", "BigInteger", "UUID", "Instant", "Duration", "LocalDate",
            "LocalDateTime", "List", "Set", "Map", "Optional", "Collection");

    public SourceInspection inspect(String source) {
        var compilationUnit = parse(source);
        if (compilationUnit.isEmpty()) {
            return SourceInspection.EMPTY;
        }
        var endpoints = new ArrayList<HttpEndpoint>();
        var entities = new LinkedHashMap<String, PersistentEntity>();
        var components = new ArrayList<SpringComponent>();
        compilationUnit.get().findAll(ClassOrInterfaceDeclaration.class).forEach(type -> {
            if (hasAnyAnnotation(type, CONTROLLER_ANNOTATIONS)) {
                endpoints.addAll(extractEndpoints(type));
            }
            if (hasAnnotation(type, "Entity")) {
                var entity = extractEntity(type);
                entities.put(entity.typeName(), entity);
            }
            var role = roleOf(type);
            if (role != ComponentRole.UNKNOWN) {
                components.add(new SpringComponent(type.getNameAsString(), role, injectedTypes(type)));
            }
        });
        return new SourceInspection(List.copyOf(endpoints), Map.copyOf(entities), List.copyOf(components));
    }

    private ComponentRole roleOf(ClassOrInterfaceDeclaration type) {
        if (hasAnyAnnotation(type, CONTROLLER_ANNOTATIONS)) {
            return ComponentRole.CONTROLLER;
        }
        if (hasAnnotation(type, "Service")) {
            return ComponentRole.SERVICE;
        }
        if (hasAnnotation(type, "Repository") || isSpringDataRepository(type)) {
            return ComponentRole.REPOSITORY;
        }
        if (hasAnnotation(type, "Entity")) {
            return ComponentRole.ENTITY;
        }
        if (hasAnnotation(type, "Configuration")) {
            return ComponentRole.CONFIGURATION;
        }
        if (hasAnnotation(type, "Component")) {
            return ComponentRole.COMPONENT;
        }
        return ComponentRole.UNKNOWN;
    }

    private static boolean isSpringDataRepository(ClassOrInterfaceDeclaration type) {
        return type.isInterface() && type.getExtendedTypes().stream()
                .anyMatch(extended -> extended.getNameAsString().endsWith("Repository"));
    }

    private List<String> injectedTypes(ClassOrInterfaceDeclaration type) {
        return type.getConstructors().stream()
                .max(java.util.Comparator.comparingInt(constructor -> constructor.getParameters().size()))
                .map(constructor -> constructor.getParameters().stream()
                        .map(parameter -> baseTypeName(parameter.getType().asString()))
                        .filter(SpringSourceInspector::looksLikeApplicationType)
                        .distinct()
                        .toList())
                .orElseGet(List::of);
    }

    private static String baseTypeName(String declaredType) {
        var type = declaredType.replace("...", "").replace("[]", "").trim();
        if (!type.contains("<")) {
            return type;
        }
        var rawType = type.substring(0, type.indexOf('<')).trim();
        if (!WRAPPER_TYPES.contains(rawType)) {
            return rawType;
        }
        var argument = type.substring(type.indexOf('<') + 1, type.lastIndexOf('>')).trim();
        return argument.contains(",") ? rawType : baseTypeName(argument);
    }

    private static boolean looksLikeApplicationType(String typeName) {
        return !typeName.isBlank()
                && Character.isUpperCase(typeName.charAt(0))
                && !JDK_TYPES.contains(typeName);
    }

    private Optional<CompilationUnit> parse(String source) {
        var configuration = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.BLEEDING_EDGE);
        var result = new JavaParser(configuration).parse(source);
        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            log.debug("Skipping unparseable source: {}", result.getProblems());
            return Optional.empty();
        }
        return result.getResult();
    }

    private List<HttpEndpoint> extractEndpoints(ClassOrInterfaceDeclaration type) {
        var basePaths = mappingPaths(type.getAnnotationByName("RequestMapping").orElse(null));
        var declaringType = type.getNameAsString();
        var endpoints = new ArrayList<HttpEndpoint>();
        for (var method : type.getMethods()) {
            for (var annotation : method.getAnnotations()) {
                var httpMethod = httpMethodOf(annotation);
                if (httpMethod == null) {
                    continue;
                }
                var methodPaths = mappingPaths(annotation);
                for (var basePath : basePaths) {
                    for (var methodPath : methodPaths) {
                        endpoints.add(new HttpEndpoint(
                                httpMethod,
                                joinPaths(basePath, methodPath),
                                declaringType,
                                signatureOf(method),
                                method.getType().asString()));
                    }
                }
            }
        }
        return endpoints;
    }

    private PersistentEntity extractEntity(ClassOrInterfaceDeclaration type) {
        var fieldTypes = new LinkedHashMap<String, String>();
        type.getFields().stream()
                .filter(field -> !field.isStatic())
                .filter(field -> !hasAnnotation(field, "Transient"))
                .forEach(field -> field.getVariables()
                        .forEach(variable -> fieldTypes.put(variable.getNameAsString(), variable.getType().asString())));
        var tableName = type.getAnnotationByName("Table")
                .flatMap(annotation -> firstStringValue(annotation, "name"))
                .orElse(type.getNameAsString());
        return new PersistentEntity(type.getNameAsString(), tableName, Map.copyOf(fieldTypes));
    }

    private String httpMethodOf(AnnotationExpr annotation) {
        var name = annotation.getNameAsString();
        var mapped = MAPPING_ANNOTATIONS.get(name);
        if (mapped != null) {
            return mapped;
        }
        if (!"RequestMapping".equals(name)) {
            return null;
        }
        return memberValue(annotation, "method")
                .map(Expression::toString)
                .map(value -> value.substring(value.lastIndexOf('.') + 1).replace("}", "").replace("{", "").trim())
                .filter(value -> !value.isBlank())
                .orElse("ANY");
    }

    private List<String> mappingPaths(AnnotationExpr annotation) {
        if (annotation == null) {
            return List.of("");
        }
        var explicit = stringValues(annotation, "value");
        if (!explicit.isEmpty()) {
            return explicit;
        }
        var byPath = stringValues(annotation, "path");
        return byPath.isEmpty() ? List.of("") : byPath;
    }

    private List<String> stringValues(AnnotationExpr annotation, String member) {
        var value = memberValue(annotation, member);
        if (value.isEmpty()) {
            return List.of();
        }
        var expression = value.get();
        if (expression instanceof ArrayInitializerExpr array) {
            return array.getValues().stream()
                    .filter(Expression::isStringLiteralExpr)
                    .map(item -> item.asStringLiteralExpr().getValue())
                    .toList();
        }
        if (expression.isStringLiteralExpr()) {
            return List.of(expression.asStringLiteralExpr().getValue());
        }
        return List.of();
    }

    private Optional<String> firstStringValue(AnnotationExpr annotation, String member) {
        return stringValues(annotation, member).stream().findFirst();
    }

    private Optional<Expression> memberValue(AnnotationExpr annotation, String member) {
        if (annotation instanceof SingleMemberAnnotationExpr single) {
            return "value".equals(member) ? Optional.of(single.getMemberValue()) : Optional.empty();
        }
        if (annotation instanceof NormalAnnotationExpr normal) {
            return normal.getPairs().stream()
                    .filter(pair -> pair.getNameAsString().equals(member))
                    .map(pair -> (Expression) pair.getValue())
                    .findFirst();
        }
        return Optional.empty();
    }

    private String signatureOf(MethodDeclaration method) {
        var parameters = method.getParameters().stream()
                .map(parameter -> parameter.getType().asString())
                .toList();
        return "%s(%s)".formatted(method.getNameAsString(), String.join(", ", parameters));
    }

    private static String joinPaths(String basePath, String methodPath) {
        var combined = (normalize(basePath) + normalize(methodPath));
        return combined.isEmpty() ? "/" : combined;
    }

    private static String normalize(String path) {
        if (path == null || path.isBlank() || "/".equals(path)) {
            return "";
        }
        var trimmed = path.trim();
        if (!trimmed.startsWith("/")) {
            trimmed = "/" + trimmed;
        }
        if (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static boolean hasAnnotation(NodeWithAnnotations<?> node, String name) {
        return node.getAnnotationByName(name).isPresent();
    }

    private static boolean hasAnyAnnotation(NodeWithAnnotations<?> node, List<String> names) {
        return names.stream().anyMatch(name -> hasAnnotation(node, name));
    }
}
