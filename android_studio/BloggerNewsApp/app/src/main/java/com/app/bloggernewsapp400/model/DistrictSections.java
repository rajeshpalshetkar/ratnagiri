package com.app.bloggernewsapp400.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class DistrictSections implements Serializable {
    public boolean enabled;
    public String title;
    public List<DistrictSection> items = new ArrayList<>();
}
