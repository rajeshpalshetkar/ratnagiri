package com.app.bloggernewsapp400.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class InformationPages implements Serializable {

    public boolean enabled;
    public String title = "महत्त्वाची माहिती";
    public List<InformationPage> pages = new ArrayList<>();

}
