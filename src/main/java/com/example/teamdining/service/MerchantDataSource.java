package com.example.teamdining.service;

import com.example.teamdining.domain.merchant.model.Merchant;

import java.util.List;

/**
 * 商户数据源插件接口。
 * 可以有不同实现：内存数据、美团数据、数据库数据等。
 */
public interface MerchantDataSource {

    /**
     * 返回可参与推荐的全部商户。
     */
    List<Merchant> listMerchants();

    /**
     * 根据一组商户 ID 返回对应商户。
     * 如果 ids 为空或 null，可以自行决定是返回全部还是空。
     */
    List<Merchant> listMerchantsByIds(List<String> ids);
}


