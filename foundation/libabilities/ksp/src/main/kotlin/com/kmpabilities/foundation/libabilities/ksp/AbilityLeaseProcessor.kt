package com.kmpabilities.foundation.libabilities.ksp

import com.google.devtools.ksp.getAllSuperTypes
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFile
import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.writeTo

/**
 * 为继承自 `com.kmpabilities.foundation.libabilities.Ability` 的所有公共接口生成：
 *  1. `${T.simpleName}Lease` 类：实现 T、`by` 委托所有业务方法、覆写 close 调用 onRelease，
 *      并在构造函数内通过 `kotlin.native.ref.createCleaner` 注册 GC 兜底。
 *  2. 自注册函数：`internal fun register${T.simpleName}Lease()`，向 LeaseFactoryRegistry 注册工厂。
 *  3. 顶层聚合函数：`fun initGeneratedLeases()`，调用全部自注册函数；启动时统一调用一次。
 *
 * KSP 选项：
 *  - `kmpabilities.lease.packageName`（可选）：生成代码所在包名，默认 `com.kmpabilities.foundation.libabilities.generated`。
 *  - `kmpabilities.lease.aggregateInit`（可选 true/false）：是否生成 initGeneratedLeases 顶层聚合函数，默认 true；
 *      若同一构建有多模块各自应用 KSP 并希望分别聚合，可在非主聚合模块设为 false。
 */
class AbilityLeaseProcessor(
    private val env: SymbolProcessorEnvironment,
) : SymbolProcessor {

    private val outputPackage: String =
        env.options["kmpabilities.lease.packageName"] ?: DEFAULT_OUTPUT_PACKAGE

    private val generateAggregator: Boolean =
        env.options["kmpabilities.lease.aggregateInit"]?.toBooleanStrictOrNull() ?: true

    private val processedAbilities: MutableList<ClassName> = mutableListOf()
    private val generatedLeaseFqns: MutableSet<String> = mutableSetOf()
    private var initWritten: Boolean = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        // Ability 接口尚未在 classpath 中（多轮处理首轮）则跳过本轮
        resolver.getClassDeclarationByNameSafe(ABILITY_FQN) ?: return emptyList()

        val candidates = resolver.getAllFiles()
            .flatMap { it.declarations }
            .filterIsInstance<KSClassDeclaration>()
            .filter { it.classKind == ClassKind.INTERFACE }
            .filter { Modifier.PRIVATE !in it.modifiers }
            .filter { decl ->
                decl.qualifiedName?.asString() != ABILITY_FQN &&
                    decl.getAllSuperTypes().any { it.declaration.qualifiedName?.asString() == ABILITY_FQN }
            }
            .toList()

        candidates.forEach { decl -> generateLease(decl) }

        return emptyList()
    }

    override fun finish() {
        if (generateAggregator && !initWritten) {
            writeAggregator()
            initWritten = true
        }
    }

    private fun generateLease(decl: KSClassDeclaration) {
        val fqn = decl.qualifiedName?.asString() ?: return
        if (!generatedLeaseFqns.add(fqn)) return

        val abilityType: ClassName = decl.toClassName()
        val leaseSimple = abilityType.simpleName + "Lease"
        val leaseClass = ClassName(outputPackage, leaseSimple)

        val onReleaseLambda = LambdaTypeName.get(returnType = UNIT)

        val cleanerProp = PropertySpec.builder("cleaner", ANY_CN)
            .addModifiers(KModifier.PRIVATE)
            .initializer(
                "%M(onRelease) { it.invoke() }",
                CREATE_CLEANER,
            )
            .addAnnotation(
                AnnotationSpec.builder(ClassName("kotlin", "Suppress"))
                    .addMember("%S", "unused")
                    .build(),
            )
            .build()

        val leaseSpec = TypeSpec.classBuilder(leaseSimple)
            .addModifiers(KModifier.INTERNAL)
            .addSuperinterface(abilityType, delegate = CodeBlock.of("target"))
            .primaryConstructor(
                FunSpec.constructorBuilder()
                    .addParameter("target", abilityType)
                    .addParameter("onRelease", onReleaseLambda)
                    .build(),
            )
            .addProperty(
                PropertySpec.builder("target", abilityType)
                    .addModifiers(KModifier.PRIVATE)
                    .initializer("target")
                    .build(),
            )
            .addProperty(
                PropertySpec.builder("onRelease", onReleaseLambda)
                    .addModifiers(KModifier.PRIVATE)
                    .initializer("onRelease")
                    .build(),
            )
            .addProperty(cleanerProp)
            .addFunction(
                FunSpec.builder("close")
                    .addModifiers(KModifier.OVERRIDE)
                    .addStatement("onRelease.invoke()")
                    .build(),
            )
            .build()

        val registerFun = FunSpec.builder("register${abilityType.simpleName}Lease")
            .addModifiers(KModifier.INTERNAL)
            .addStatement(
                "%T.register(%T::class) { target, onRelease -> %T(target, onRelease) }",
                LEASE_FACTORY_REGISTRY,
                abilityType,
                leaseClass,
            )
            .build()

        val originating = decl.containingFile?.let { arrayOf(it) } ?: emptyArray()

        FileSpec.builder(outputPackage, leaseSimple)
            .addAnnotation(
                AnnotationSpec.builder(OPT_IN_CN)
                    .useSiteTarget(AnnotationSpec.UseSiteTarget.FILE)
                    .addMember("%T::class", EXPERIMENTAL_NATIVE_API_CN)
                    .build(),
            )
            .addType(leaseSpec)
            .addFunction(registerFun)
            .build()
            .writeTo(env.codeGenerator, Dependencies(aggregating = false, *originating))

        processedAbilities += abilityType
    }

    private fun writeAggregator() {
        if (processedAbilities.isEmpty()) return

        val initFunBuilder = FunSpec.builder("initGeneratedLeases")
            .addModifiers(KModifier.PUBLIC)
            .addKdoc(
                "由 KSP 在编译期生成。调用一次即可把全部生成的 XxxLease 工厂注册到\n" +
                    "[%T]。iOS / Native 端在启动时必须调用一次（通常由 shared:startApp() 负责）。\n" +
                    "Android 端调用是无害的 no-op，因为 Android 用 JVM Proxy 直接生成 Lease。",
                LEASE_FACTORY_REGISTRY,
            )

        processedAbilities.distinct().forEach { ability ->
            initFunBuilder.addStatement("register${ability.simpleName}Lease()")
        }

        FileSpec.builder(outputPackage, "GeneratedLeasesInit")
            .addFunction(initFunBuilder.build())
            .build()
            .writeTo(env.codeGenerator, Dependencies(aggregating = true, *emptyArray<KSFile>()))
    }

    private fun Resolver.getClassDeclarationByNameSafe(fqn: String): KSClassDeclaration? =
        try {
            getClassDeclarationByName(getKSNameFromString(fqn))
        } catch (_: Throwable) {
            null
        }

    private companion object {
        const val ABILITY_FQN = "com.kmpabilities.foundation.libabilities.Ability"
        const val DEFAULT_OUTPUT_PACKAGE = "com.kmpabilities.foundation.libabilities.generated"

        val LEASE_FACTORY_REGISTRY = ClassName(
            "com.kmpabilities.foundation.libabilities.lease",
            "LeaseFactoryRegistry",
        )

        val CREATE_CLEANER = MemberName("kotlin.native.ref", "createCleaner")
        val OPT_IN_CN = ClassName("kotlin", "OptIn")
        val EXPERIMENTAL_NATIVE_API_CN = ClassName("kotlin.experimental", "ExperimentalNativeApi")
        val ANY_CN: ClassName = Any::class.asClassName()
    }
}

class AbilityLeaseProcessorProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        AbilityLeaseProcessor(environment)
}
