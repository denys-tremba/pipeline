package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Duration;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.cloudwatch.Alarm;
import software.amazon.awscdk.services.cloudwatch.ComparisonOperator;
import software.amazon.awscdk.services.cloudwatch.MetricOptions;
import software.amazon.awscdk.services.cloudwatch.Stats;
import software.amazon.awscdk.services.codebuild.BuildSpec;
import software.amazon.awscdk.services.codebuild.Project;
import software.amazon.awscdk.services.codedeploy.LambdaDeploymentConfig;
import software.amazon.awscdk.services.codedeploy.LambdaDeploymentGroup;
import software.amazon.awscdk.services.codedeploy.TimeBasedCanaryTrafficRouting;
import software.amazon.awscdk.services.lambda.*;
import software.amazon.awscdk.services.lambda.Runtime;
import software.constructs.Construct;

import java.util.List;
import java.util.Map;
// import software.amazon.awscdk.Duration;
// import software.amazon.awscdk.services.sqs.Queue;

public class AppStack extends Stack {

    private final CfnOutput functionUrl;

    public AppStack(final Construct scope, final String id) {
        this(scope, id, null);
    }

    public AppStack(final Construct scope, final String id, final StackProps props) {
        super(scope, id, props);

        String commitHash = System.getenv("CODEBUILD_RESOLVED_SOURCE_VERSION");
        if (commitHash == null || commitHash.isBlank()) {
            commitHash = "local";
        }

        Function function = Function.Builder.create(this, "DefaultFunction")
                .runtime(Runtime.JAVA_21)
                .code(Code.fromAsset("../app/target/app.jar"))
                .handler("com.myorg.App")
                .environment(Map.of("COMMIT_HASH", commitHash))
                .build();


        Alias alias = Alias.Builder.create(this, "LiveAlias")
                .version(function.getCurrentVersion())
                .aliasName("Live")
                .build();

        FunctionUrl functionUrl = alias.addFunctionUrl(FunctionUrlOptions.builder().authType(FunctionUrlAuthType.NONE).build());

        this.functionUrl = CfnOutput.Builder.create(this, "FunctionUrl").value(functionUrl.getUrl()).build();

        LambdaDeploymentConfig config = LambdaDeploymentConfig.Builder.create(this, "CustomConfig")
                .trafficRouting(TimeBasedCanaryTrafficRouting.Builder.create()
                        .interval(Duration.minutes(5))
                        .percentage(10)
                        .build())
                .build();



        MetricOptions metricOptions = MetricOptions.builder()
                .period(Duration.minutes(1))
                .dimensionsMap(Map.of("Resource", function.getFunctionName() + ":" + alias.getAliasName(), "FunctionName", function.getFunctionName(), "ExecutedVersion", function.getCurrentVersion().getVersion()))
                .statistic(Stats.SUM)
                .build();

        Alarm alarm = Alarm.Builder.create(this, "DefaultAlarm")
                .metric(alias.metricErrors(metricOptions))
                .comparisonOperator(ComparisonOperator.GREATER_THAN_THRESHOLD)
                .threshold(0)
                .evaluationPeriods(1)
                .build();

        LambdaDeploymentGroup deploymentGroup = LambdaDeploymentGroup.Builder.create(this, "BlueGreenDeployment")
                .alias(alias)
                .deploymentConfig(config)
                .alarms(List.of(alarm))
                .build();
    }

    public CfnOutput getFunctionUrl() {
        return functionUrl;
    }
}
