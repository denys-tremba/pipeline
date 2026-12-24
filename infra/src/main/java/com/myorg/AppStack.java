package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.codebuild.BuildSpec;
import software.amazon.awscdk.services.codebuild.Project;
import software.amazon.awscdk.services.lambda.*;
import software.amazon.awscdk.services.lambda.Runtime;
import software.constructs.Construct;
// import software.amazon.awscdk.Duration;
// import software.amazon.awscdk.services.sqs.Queue;

public class AppStack extends Stack {

    private final CfnOutput functionUrl;

    public AppStack(final Construct scope, final String id) {
        this(scope, id, null);
    }

    public AppStack(final Construct scope, final String id, final StackProps props) {
        super(scope, id, props);

        Function function = Function.Builder.create(this, "DefaultFunction")
                .runtime(Runtime.JAVA_21)
                .code(Code.fromAsset("../app/target/app.jar"))
                .handler("com.myorg.App")
                .build();

        FunctionUrl functionUrl = function.addFunctionUrl(FunctionUrlOptions.builder().authType(FunctionUrlAuthType.NONE).build());

        this.functionUrl = CfnOutput.Builder.create(this, "FunctionUrl").value(functionUrl.getUrl()).build();
    }

    public CfnOutput getFunctionUrl() {
        return functionUrl;
    }
}
