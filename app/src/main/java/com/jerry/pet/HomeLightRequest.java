package com.jerry.pet;

import java.net.URI;

/** Only one named light and one built-in service can be sent after user review. */
final class HomeLightRequest {
    final URI endpoint;
    final String body;
    HomeLightRequest(URI endpoint,String body){this.endpoint=endpoint;this.body=body;}
    static HomeLightRequest create(String base,String entity,int level){
        if(base==null||base.length()>350||entity==null||!entity.matches("light\\.[a-z0-9_]{1,60}")||level<0||level>100)
            throw new IllegalArgumentException("Use a light.entity_name and 0–100% brightness.");
        URI origin=URI.create(base.trim());
        if(!"https".equals(origin.getScheme())||origin.getHost()==null||origin.getUserInfo()!=null
            ||origin.getQuery()!=null||origin.getFragment()!=null
            ||!(origin.getPath().isEmpty()||origin.getPath().equals("/")))
            throw new IllegalArgumentException("Use the Home Assistant HTTPS address without a path.");
        String action=level==0?"turn_off":"turn_on";
        return new HomeLightRequest(origin.resolve("/api/services/light/"+action),
            "{\"entity_id\":\""+entity+"\""+(level==0?"":",\"brightness_pct\":"+level)+"}");
    }
}
