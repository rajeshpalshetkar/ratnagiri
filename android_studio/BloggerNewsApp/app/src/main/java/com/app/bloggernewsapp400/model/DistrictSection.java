package com.app.bloggernewsapp400.model;

import java.io.Serializable;

public class DistrictSection implements Serializable {
    public String id;
    public String title;
    public String description;
    public String slug;
    public String icon;
    public boolean enabled = true;
    public int order;
}
