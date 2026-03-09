package com.linkpay.orderBase.util;

import cn.hutool.core.util.ObjectUtil;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.util.*;
import org.apache.commons.codec.binary.Base64;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

public class SignUtil {

    public static void removeNull(Map<String, String> params){

        Iterator<Map.Entry<String, String>> it = params.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, String> entry = it.next();
            if (ObjectUtil.isEmpty(entry.getValue())){
                it.remove();
            }
        }
    }
    public static String createBaseString(Map<String, String> params) {
        removeNull(params);
        List<String> keys = new ArrayList<String>(params.keySet());
        Collections.sort(keys);
        String baseString = "";
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            String value = params.get(key);
            if (i == keys.size() - 1) {
                baseString = baseString + key + "=" + value;
            } else {
                baseString = baseString + key + "=" + value + "&";
            }
        }
        return baseString;
    }


    public static String signRSA(String data, String priKeyStr, String keyAlgorithm, String signatureAlgorithm) throws Exception {

        byte[] priKey = Base64.decodeBase64(priKeyStr);
        PKCS8EncodedKeySpec pkcs8KeySpec = new PKCS8EncodedKeySpec(priKey);
        KeyFactory keyFactory = KeyFactory.getInstance(keyAlgorithm);
        PrivateKey privateKey = keyFactory.generatePrivate(pkcs8KeySpec);
        Signature signature = Signature.getInstance(signatureAlgorithm);
        signature.initSign(privateKey);
        signature.update(data.getBytes());
        return Base64.encodeBase64String(signature.sign());

    }
}
