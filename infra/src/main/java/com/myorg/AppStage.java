package com.myorg;


import software.amazon.awscdk.App;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.Stage;
import software.amazon.awscdk.StageProps;
import software.constructs.Construct;

public class AppStage extends Stage {

    private final AppStack appStack;

    public AppStage(Construct scope, String id, StageProps props) {
        super(scope, id, props);
        appStack = new AppStack(this, "AppStack", StackProps.builder().build());
    }

    public AppStack getAppStack() {
        return appStack;
    }
}

