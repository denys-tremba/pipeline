package com.myorg;

import software.amazon.awscdk.*;
import software.amazon.awscdk.pipelines.*;
import software.amazon.awscdk.services.cloudwatch.Alarm;
import software.amazon.awscdk.services.codebuild.*;
import software.constructs.Construct;

import java.util.List;
import java.util.Map;
// import software.amazon.awscdk.Duration;
// import software.amazon.awscdk.services.sqs.Queue;

public class PipelineStack extends Stack {
    public PipelineStack(final Construct scope, final String id) {
        this(scope, id, null);
    }

    public PipelineStack(final Construct scope, final String id, final StackProps props) {
        super(scope, id, props);
        CodeBuildStep synthStep = CodeBuildStep.Builder.create("Synth")
                .partialBuildSpec(BuildSpec.fromObject(Map.of("phases", Map.of("install", Map.of("runtime-versions", Map.of("java", "corretto21"))))))
                .input(CodePipelineSource.connection("denys-tremba/pipeline", "main", ConnectionSourceOptions.builder().connectionArn("arn:aws:codeconnections:eu-north-1:628774668546:connection/e25183cc-3085-4ee9-aa61-142e0a19e677").build()))
                .commands(List.of("java --version",
                        "npm install -g aws-cdk",
                        "mvn clean verify --projects app --debug --batch-mode --no-transfer-progress ",
                        "cd infra",
                        "cdk synth"))
                .primaryOutputDirectory("infra/cdk.out")
                .build();

        CodePipeline codePipeline = CodePipeline.Builder.create(this, "DefaultPipeline")
                .synth(synthStep)
                .build();

        AppStage staging = new AppStage(this, "Staging", StageProps.builder().build());
        ShellStep postStaging = ShellStep.Builder.create("Validate endpoint")
                .envFromCfnOutputs(Map.of("FUNCTION_URL", staging.getAppStack().getFunctionUrl()))
                .commands(List.of("curl -Ssf $FUNCTION_URL")).build();
        codePipeline.addStage(staging, AddStageOpts.builder().post(List.of(postStaging)).build());

        AppStage prod = new AppStage(this, "Prod", StageProps.builder().build());
        ManualApprovalStep preProd = ManualApprovalStep.Builder.create("Approve promotion to prod")
                .comment("Please validate changes")
                .build();
        codePipeline.addStage(prod, AddStageOpts.builder().pre(List.of(preProd)).build());

    }
}
