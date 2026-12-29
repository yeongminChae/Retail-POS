package com.toyproject.pos;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * 기능별 패키지 경계 (PO1 명세 2.6 · 2.7).
 *
 * <p>기능이 새로 생기면 {@link #ALLOWED} 표를 명세 2.7과 함께 고친다.</p>
 */
class ArchitectureTest {

    private static final String ROOT = "com.toyproject.pos";

    /** 기능 → 의존해도 되는 기능 (명세 2.7, 2026-12-20 확정). 아직 없는 기능도 미리 적어 둔다. */
    static final Map<String, Set<String>> ALLOWED = Map.of(
            "sale", Set.of("master", "payment"),
            "payment", Set.of(),
            "master", Set.of(),
            "returns", Set.of("sale", "payment", "master"),
            "closing", Set.of("sale", "outbox"),
            "outbox", Set.of(),
            "auth", Set.of("master"),
            "ops", Set.of("sale", "payment", "master", "returns", "closing", "outbox", "auth"));

    /** 기능 안의 계층. 앞 계층은 뒤 계층만 쓴다. */
    private static final List<String> LAYERS = List.of("controller", "service", "repository", "persistence");

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ROOT);
    }

    private static String pkg(String feature) {
        return ROOT + "." + feature + "..";
    }

    private static String[] pkgs(Iterable<String> features) {
        List<String> result = new ArrayList<>();
        features.forEach(f -> result.add(pkg(f)));
        return result.toArray(String[]::new);
    }

    @Test
    @DisplayName("규칙 1: 기능 패키지 사이에 순환 의존이 없다")
    void noCycles() {
        slices().matching(ROOT + ".(*)..").should().beFreeOfCycles().check(classes);
    }

    @Test
    @DisplayName("규칙 2: common은 어떤 기능에도 의존하지 않는다")
    void commonDependsOnNoFeature() {
        noClasses().that().resideInAPackage(pkg("common"))
                .should().dependOnClassesThat().resideInAnyPackage(pkgs(ALLOWED.keySet()))
                .check(classes);
    }

    @Test
    @DisplayName("규칙 3: 기능 간 의존은 허용 표에 있는 방향만")
    void featureDependenciesFollowAllowedTable() {
        ALLOWED.forEach((feature, allowed) -> {
            List<String> forbidden = ALLOWED.keySet().stream()
                    .filter(other -> !other.equals(feature) && !allowed.contains(other))
                    .toList();
            if (forbidden.isEmpty()) return;
            ArchRule rule = noClasses().that().resideInAPackage(pkg(feature))
                    .should().dependOnClassesThat().resideInAnyPackage(pkgs(forbidden))
                    .allowEmptyShould(true)
                    .as(feature + "는 " + forbidden + "에 의존하지 않는다");
            rule.check(classes);
        });
    }

    @Test
    @DisplayName("규칙 4: 기능 안에서는 controller → service → repository → persistence 방향만")
    void layersInsideFeature() {
        for (int i = 0; i < LAYERS.size(); i++) {
            List<String> upper = LAYERS.subList(0, i);           // 자기보다 앞 계층은 쓰지 않는다
            List<String> skip = i + 2 <= LAYERS.size() ? LAYERS.subList(i + 2, LAYERS.size()) : List.of(); // 한 단계 건너뛰기 금지
            List<String> forbidden = new ArrayList<>(upper);
            forbidden.addAll(skip);
            if (forbidden.isEmpty()) continue;
            String[] targets = forbidden.stream().map(l -> ROOT + ".*." + l + "..").toArray(String[]::new);
            noClasses().that().resideInAPackage(ROOT + ".*." + LAYERS.get(i) + "..")
                    .should().dependOnClassesThat().resideInAnyPackage(targets)
                    .allowEmptyShould(true)
                    .as(LAYERS.get(i) + "는 " + forbidden + "를 쓰지 않는다")
                    .check(classes);
        }
    }

    @Test
    @DisplayName("규칙 5: 다른 기능의 repository · persistence는 쓰지 않는다")
    void noForeignRepositoryOrPersistence() {
        ALLOWED.keySet().forEach(feature -> {
            String[] targets = ALLOWED.keySet().stream()
                    .filter(other -> !other.equals(feature))
                    .flatMap(other -> java.util.stream.Stream.of(
                            ROOT + "." + other + ".repository..",
                            ROOT + "." + other + ".persistence.."))
                    .toArray(String[]::new);
            noClasses().that().resideInAPackage(pkg(feature))
                    .should().dependOnClassesThat().resideInAnyPackage(targets)
                    .allowEmptyShould(true)
                    .as(feature + "는 다른 기능의 repository · persistence를 쓰지 않는다")
                    .check(classes);
        });
    }
}
