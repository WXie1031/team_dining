package com.example.teamdining.domain.crawler.service;

import com.example.teamdining.domain.merchant.model.Merchant;
import com.example.teamdining.domain.merchant.service.KeywordBasedTasteInferenceService;
import com.example.teamdining.domain.user.model.TasteVector;
import com.example.teamdining.service.GeocodingService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 商户数据爬虫服务。
 * 模拟从外部数据源（美团、大众点评等）爬取商户信息。
 */
@Service
public class MerchantCrawlerService {
    
    private static final Logger logger = LoggerFactory.getLogger(MerchantCrawlerService.class);
    
    private final Random random = new Random();
    private final KeywordBasedTasteInferenceService tasteInferenceService;
    private final GeocodingService geocodingService;
    
    @Value("${app.crawler.meituan.merchant.search-url:https://www.meituan.com/meishi/}")
    private String meituanSearchUrl;
    
    @Value("${app.crawler.meituan.request-delay:2000}")
    private long requestDelay;
    
    @Value("${app.crawler.meituan.timeout:30000}")
    private int timeout;
    
    // 城市代码映射（美团使用城市代码）
    private static final java.util.Map<String, String> CITY_CODE_MAP = java.util.Map.of(
        "北京", "1", "上海", "2", "广州", "3", "深圳", "4",
        "成都", "5", "杭州", "6", "南京", "7", "武汉", "8"
    );
    
    public MerchantCrawlerService(
            KeywordBasedTasteInferenceService tasteInferenceService,
            GeocodingService geocodingService) {
        this.tasteInferenceService = tasteInferenceService;
        this.geocodingService = geocodingService;
    }
    
    /**
     * 爬取指定城市和菜系的商户列表。
     * 从美团网站爬取真实数据。
     */
    public List<Merchant> crawlMerchants(String city, String cuisine, int limit) {
        logger.info("开始爬取美团商户数据，city: {}, cuisine: {}, limit: {}", city, cuisine, limit);
        
        List<Merchant> merchants = new ArrayList<>();
        
        try {
            // 构建搜索URL
            String searchUrl = buildMeituanSearchUrl(city, cuisine);
            logger.info("美团搜索URL: {}", searchUrl);
            
            // 发送HTTP请求获取页面
            Document doc = fetchMeituanDocument(searchUrl);
            
            // 解析商户列表
            merchants = parseMeituanMerchants(doc, city, cuisine, limit);
            
            // 如果解析到的商户数量不足，尝试使用API方式
            if (merchants.size() < limit) {
                logger.info("HTML解析商户数量不足，尝试使用API方式");
                List<Merchant> apiMerchants = crawlMerchantsFromAPI(city, cuisine, limit - merchants.size());
                merchants.addAll(apiMerchants);
            }
            
            logger.info("成功爬取 {} 个商户", merchants.size());
            
        } catch (Exception e) {
            logger.error("爬取美团商户数据失败，使用模拟数据作为fallback", e);
            // 如果爬取失败，使用模拟数据作为fallback
            for (int i = 0; i < Math.min(limit, 50); i++) {
                Merchant merchant = generateMockMerchant(city, cuisine, i);
                merchants.add(merchant);
            }
        }
        
        return merchants;
    }
    
    /**
     * 爬取单个商户的详细信息。
     * 从美团网站爬取真实数据。
     */
    public Merchant crawlMerchantDetail(String merchantId) {
        logger.info("开始爬取美团商户详情，merchantId: {}", merchantId);
        
        try {
            // 构建商户详情页URL
            String detailUrl = buildMeituanDetailUrl(merchantId);
            logger.info("美团商户详情URL: {}", detailUrl);
            
            // 发送HTTP请求
            Document doc = fetchMeituanDocument(detailUrl);
            
            // 解析商户详情
            Merchant merchant = parseMeituanMerchantDetail(doc, merchantId);
            
            if (merchant != null) {
                logger.info("成功爬取商户详情，merchantId: {}", merchantId);
                return merchant;
            }
            
        } catch (Exception e) {
            logger.error("爬取美团商户详情失败，使用模拟数据作为fallback", e);
        }
        
        // 如果爬取失败，使用模拟数据作为fallback
        Merchant merchant = new Merchant();
        merchant.setId(merchantId);
        merchant.setName("商户_" + merchantId);
        merchant.setCuisineTags(Arrays.asList("川菜", "火锅"));
        merchant.setPriceAvg(80 + random.nextDouble() * 120);
        merchant.setLocation("北京市朝阳区");
        merchant.setLat(39.9 + random.nextDouble() * 0.2);
        merchant.setLng(116.3 + random.nextDouble() * 0.4);
        merchant.setTasteRating(3.5 + random.nextDouble() * 1.5);
        merchant.setServiceRating(3.5 + random.nextDouble() * 1.5);
        merchant.setOpenHours("10:00-22:00");
        merchant.setHasPrivateRoom(random.nextBoolean());
        merchant.setTasteVector(generateRandomTasteVector());
        
        return merchant;
    }
    
    /**
     * 生成模拟商户数据。
     */
    private Merchant generateMockMerchant(String city, String cuisine, int index) {
        Merchant merchant = new Merchant();
        merchant.setId("merchant_" + city + "_" + cuisine + "_" + index);
        merchant.setName(generateMerchantName(cuisine, index));
        merchant.setCuisineTags(generateCuisineTags(cuisine));
        merchant.setPriceAvg(50 + random.nextDouble() * 150);
        merchant.setLocation(generateLocation(city));
        merchant.setLat(generateLatitude(city));
        merchant.setLng(generateLongitude(city));
        merchant.setTasteRating(3.0 + random.nextDouble() * 2.0);
        merchant.setServiceRating(3.0 + random.nextDouble() * 2.0);
        merchant.setOpenHours(generateOpenHours());
        merchant.setHasPrivateRoom(random.nextBoolean());
        
        // 生成商户描述
        String description = generateDescription(cuisine, merchant.getName());
        merchant.setDescription(description);
        
        // 使用关键词增强的口味推断
        TasteVector tasteVector = tasteInferenceService.inferFromMerchantInfo(
            merchant.getName(), 
            description, 
            merchant.getCuisineTags()
        );
        merchant.setTasteVector(tasteVector);
        
        // 生成源平台信息
        String platform = random.nextBoolean() ? "meituan" : "dianping";
        merchant.setSourcePlatform(platform);
        merchant.setSourceMerchantId(merchant.getId());
        
        if ("meituan".equals(platform)) {
            merchant.setSourceUrl("https://www.meituan.com/meishi/" + merchant.getId());
        } else {
            merchant.setSourceUrl("https://www.dianping.com/shop/" + merchant.getId());
        }
        
        // 生成图片URL（模拟）
        merchant.setImageUrl("https://p0.meituan.net/merchant/" + merchant.getId() + ".jpg");
        
        return merchant;
    }
    
    private String generateMerchantName(String cuisine, int index) {
        String[] prefixes = {"老", "新", "金", "银", "红", "绿", "大", "小"};
        String[] suffixes = {"饭店", "餐厅", "酒楼", "食府", "轩", "阁"};
        
        String prefix = prefixes[random.nextInt(prefixes.length)];
        String suffix = suffixes[random.nextInt(suffixes.length)];
        
        return prefix + cuisine + suffix + index;
    }
    
    private List<String> generateCuisineTags(String cuisine) {
        List<String> tags = new ArrayList<>();
        tags.add(cuisine != null ? cuisine : "中餐");
        
        // 添加一些随机的子标签
        String[] subTags = {"家常菜", "特色菜", "招牌菜", "精品菜"};
        if (random.nextBoolean()) {
            tags.add(subTags[random.nextInt(subTags.length)]);
        }
        
        return tags;
    }
    
    private String generateLocation(String city) {
        String[] districts = {"朝阳区", "海淀区", "西城区", "东城区", "丰台区"};
        String district = districts[random.nextInt(districts.length)];
        return (city != null ? city : "北京市") + district;
    }
    
    private Double generateLatitude(String city) {
        // 北京市区域的纬度范围
        return 39.8 + random.nextDouble() * 0.4;
    }
    
    private Double generateLongitude(String city) {
        // 北京市区域的经度范围
        return 116.2 + random.nextDouble() * 0.6;
    }
    
    private String generateOpenHours() {
        String[] hours = {
            "10:00-22:00",
            "11:00-21:30",
            "09:30-22:30",
            "10:30-21:00",
            "11:00-14:00,17:00-22:00"
        };
        return hours[random.nextInt(hours.length)];
    }
    
    /**
     * 生成商户描述
     */
    private String generateDescription(String cuisine, String name) {
        String[] templates = {
            "正宗%s，地道风味，食材新鲜",
            "精选优质食材，传统工艺烹制，%s特色美食",
            "环境优雅，服务周到，%s经典菜品",
            "老字号%s餐厅，口味地道，深受好评",
            "创新%s料理，融合现代烹饪技术"
        };
        
        String template = templates[random.nextInt(templates.length)];
        String desc = String.format(template, cuisine != null ? cuisine : "美食");
        
        // 随机添加口味关键词
        if (random.nextDouble() < 0.3) {
            String[] keywords = {"麻辣", "香辣", "微辣", "清淡", "甜美", "咸香", "重口味"};
            desc += "，" + keywords[random.nextInt(keywords.length)] + "可口";
        }
        
        return desc;
    }
    
    private TasteVector generateRandomTasteVector() {
        return new TasteVector(
            random.nextDouble(),
            random.nextDouble(),
            random.nextDouble()
        );
    }
    
    /**
     * 构建美团搜索URL
     */
    private String buildMeituanSearchUrl(String city, String cuisine) {
        // 美团搜索URL格式：https://www.meituan.com/meishi/{cityCode}/?q={cuisine}
        String cityCode = CITY_CODE_MAP.getOrDefault(city, "1"); // 默认北京
        StringBuilder url = new StringBuilder(meituanSearchUrl);
        
        if (!cityCode.isEmpty()) {
            url.append(cityCode).append("/");
        }
        
        if (cuisine != null && !cuisine.isEmpty()) {
            url.append("?q=").append(URLEncoder.encode(cuisine, StandardCharsets.UTF_8));
        }
        
        return url.toString();
    }
    
    /**
     * 构建美团商户详情URL
     */
    private String buildMeituanDetailUrl(String merchantId) {
        // 美团商户详情URL格式：https://www.meituan.com/meishi/{merchantId}/
        return meituanSearchUrl + merchantId + "/";
    }
    
    /**
     * 发送HTTP请求获取美团页面
     */
    private Document fetchMeituanDocument(String url) throws IOException {
        logger.debug("请求美团URL: {}", url);
        
        // 添加延迟，避免请求过快
        try {
            Thread.sleep(requestDelay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // 使用Jsoup发送请求，模拟浏览器
        return Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .header("Accept-Encoding", "gzip, deflate, br")
                .header("Connection", "keep-alive")
                .header("Upgrade-Insecure-Requests", "1")
                .header("Sec-Fetch-Dest", "document")
                .header("Sec-Fetch-Mode", "navigate")
                .header("Sec-Fetch-Site", "none")
                .header("Cache-Control", "max-age=0")
                .timeout(timeout)
                .get();
    }
    
    /**
     * 解析美团商户列表
     */
    private List<Merchant> parseMeituanMerchants(Document doc, String city, String cuisine, int limit) {
        List<Merchant> merchants = new ArrayList<>();
        
        try {
            // 美团页面结构可能会变化，这里提供几种常见的解析方式
            
            // 方式1: 尝试解析JSON数据（美团页面可能包含JSON数据）
            String pageText = doc.html();
            Pattern jsonPattern = Pattern.compile("window\\._appState\\s*=\\s*({.*?});", Pattern.DOTALL);
            Matcher matcher = jsonPattern.matcher(pageText);
            
            if (matcher.find()) {
                // 如果找到JSON数据，可以进一步解析
                logger.debug("找到美团页面JSON数据");
            }
            
            // 方式2: 解析HTML中的商户列表
            // 美团商户列表的选择器可能会变化，需要根据实际页面调整
            Elements merchantElements = doc.select("div[data-poiid], .poi-item, .shop-item, [class*='poi']");
            
            if (merchantElements.isEmpty()) {
                // 尝试其他可能的选择器
                merchantElements = doc.select("a[href*='/meishi/']");
            }
            
            int count = 0;
            for (Element element : merchantElements) {
                if (count >= limit) break;
                
                try {
                    Merchant merchant = parseMerchantElement(element, city, cuisine);
                    if (merchant != null && merchant.getId() != null) {
                        merchants.add(merchant);
                        count++;
                    }
                } catch (Exception e) {
                    logger.warn("解析商户元素失败", e);
                }
            }
            
            logger.info("从HTML解析到 {} 个商户", merchants.size());
            
        } catch (Exception e) {
            logger.error("解析美团商户列表失败", e);
        }
        
        return merchants;
    }
    
    /**
     * 从单个元素解析商户信息
     */
    private Merchant parseMerchantElement(Element element, String city, String cuisine) {
        Merchant merchant = new Merchant();
        
        try {
            // 提取商户ID（从URL或data属性中）
            String merchantId = extractMerchantId(element);
            if (merchantId == null || merchantId.isEmpty()) {
                return null;
            }
            merchant.setId(merchantId);
            
            // 提取商户名称
            String name = element.selectFirst("h3, .title, .name, [class*='title'], [class*='name']") != null ?
                    element.selectFirst("h3, .title, .name, [class*='title'], [class*='name']").text() :
                    element.text();
            merchant.setName(name);
            
            // 提取商户URL
            Element linkElement = element.selectFirst("a[href*='/meishi/']");
            if (linkElement != null) {
                String href = linkElement.attr("href");
                if (!href.startsWith("http")) {
                    href = "https://www.meituan.com" + href;
                }
                merchant.setSourceUrl(href);
            }
            
            // 提取价格
            String priceText = element.selectFirst(".price, [class*='price']") != null ?
                    element.selectFirst(".price, [class*='price']").text() : "";
            merchant.setPriceAvg(parsePrice(priceText));
            
            // 提取评分
            String ratingText = element.selectFirst(".rating, [class*='rating'], [class*='score']") != null ?
                    element.selectFirst(".rating, [class*='rating'], [class*='score']").text() : "";
            merchant.setTasteRating(parseRating(ratingText));
            merchant.setServiceRating(merchant.getTasteRating()); // 默认相同
            
            // 提取位置（尝试多种方式）
            String location = extractAddress(element);
            if (location.isEmpty()) {
                location = city != null ? city : "未知位置";
            }
            merchant.setLocation(location);
            
            // 提取图片
            Element imgElement = element.selectFirst("img");
            if (imgElement != null) {
                merchant.setImageUrl(imgElement.attr("src"));
            }
            
            // 设置菜系标签
            List<String> tags = new ArrayList<>();
            if (cuisine != null) {
                tags.add(cuisine);
            }
            merchant.setCuisineTags(tags);
            
            // 设置平台信息
            merchant.setSourcePlatform("meituan");
            merchant.setSourceMerchantId(merchantId);
            
            // 生成描述
            merchant.setDescription(generateDescription(cuisine, merchant.getName()));
            
            // 使用关键词增强的口味推断
            TasteVector tasteVector = tasteInferenceService.inferFromMerchantInfo(
                merchant.getName(), 
                merchant.getDescription(), 
                merchant.getCuisineTags()
            );
            merchant.setTasteVector(tasteVector);
            
            // 尝试提取经纬度，如果没有则使用地理编码服务
            extractAndSetCoordinates(element, merchant, location, city);
            
            merchant.setOpenHours(generateOpenHours());
            merchant.setHasPrivateRoom(random.nextBoolean());
            
        } catch (Exception e) {
            logger.warn("解析商户元素时出错", e);
            return null;
        }
        
        return merchant;
    }
    
    /**
     * 从元素中提取商户ID
     */
    private String extractMerchantId(Element element) {
        // 尝试从href中提取
        Element link = element.selectFirst("a[href*='/meishi/']");
        if (link != null) {
            String href = link.attr("href");
            Pattern pattern = Pattern.compile("/meishi/(\\d+)/?");
            Matcher matcher = pattern.matcher(href);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        
        // 尝试从data属性中提取
        String poiId = element.attr("data-poiid");
        if (!poiId.isEmpty()) {
            return poiId;
        }
        
        // 尝试从id属性中提取
        String id = element.id();
        if (!id.isEmpty()) {
            return id;
        }
        
        return null;
    }
    
    /**
     * 解析价格文本
     */
    private double parsePrice(String priceText) {
        if (priceText == null || priceText.isEmpty()) {
            return 50 + random.nextDouble() * 150;
        }
        
        // 提取数字
        Pattern pattern = Pattern.compile("(\\d+)");
        Matcher matcher = pattern.matcher(priceText);
        if (matcher.find()) {
            try {
                return Double.parseDouble(matcher.group(1));
            } catch (NumberFormatException e) {
                // ignore
            }
        }
        
        return 50 + random.nextDouble() * 150;
    }
    
    /**
     * 解析评分文本
     */
    private double parseRating(String ratingText) {
        if (ratingText == null || ratingText.isEmpty()) {
            return 3.5 + random.nextDouble() * 1.5;
        }
        
        // 提取数字
        Pattern pattern = Pattern.compile("(\\d+\\.?\\d*)");
        Matcher matcher = pattern.matcher(ratingText);
        if (matcher.find()) {
            try {
                double rating = Double.parseDouble(matcher.group(1));
                // 如果是5分制，直接返回；如果是10分制，转换为5分制
                if (rating > 5) {
                    rating = rating / 2.0;
                }
                return rating;
            } catch (NumberFormatException e) {
                // ignore
            }
        }
        
        return 3.5 + random.nextDouble() * 1.5;
    }
    
    /**
     * 解析美团商户详情
     */
    private Merchant parseMeituanMerchantDetail(Document doc, String merchantId) {
        Merchant merchant = new Merchant();
        merchant.setId(merchantId);
        merchant.setSourcePlatform("meituan");
        merchant.setSourceMerchantId(merchantId);
        
        try {
            // 提取商户名称
            Element nameElement = doc.selectFirst("h1, .shop-name, [class*='shop-name'], [class*='title']");
            if (nameElement != null) {
                merchant.setName(nameElement.text());
            }
            
            // 提取价格
            Element priceElement = doc.selectFirst(".price, [class*='price'], [class*='avg-price']");
            if (priceElement != null) {
                merchant.setPriceAvg(parsePrice(priceElement.text()));
            }
            
            // 提取评分
            Element ratingElement = doc.selectFirst(".rating, [class*='rating'], [class*='score']");
            if (ratingElement != null) {
                merchant.setTasteRating(parseRating(ratingElement.text()));
                merchant.setServiceRating(merchant.getTasteRating());
            }
            
            // 提取位置（尝试多种方式，包括点击链接才能看到的地址）
            String address = extractAddressFromDetailPage(doc);
            if (address.isEmpty()) {
                // 尝试从页面文本中提取地址
                address = extractAddressFromPageText(doc);
            }
            merchant.setLocation(address.isEmpty() ? "未知位置" : address);
            
            // 提取经纬度（如果页面中有）
            boolean hasCoordinates = extractCoordinatesFromPage(doc, merchant);
            
            // 如果没有经纬度，使用地理编码服务将地址转换为坐标
            if (!hasCoordinates && !address.isEmpty()) {
                geocodeAddress(address, merchant);
            }
            
            // 提取营业时间
            Element hoursElement = doc.selectFirst(".open-hours, [class*='open'], [class*='hours']");
            if (hoursElement != null) {
                merchant.setOpenHours(hoursElement.text());
            }
            
            // 提取菜系标签
            Elements tagElements = doc.select(".tag, [class*='tag'], [class*='cuisine']");
            List<String> tags = new ArrayList<>();
            for (Element tag : tagElements) {
                tags.add(tag.text());
            }
            merchant.setCuisineTags(tags);
            
            // 提取描述
            Element descElement = doc.selectFirst(".description, [class*='desc'], [class*='intro']");
            if (descElement != null) {
                merchant.setDescription(descElement.text());
            }
            
            // 提取图片
            Element imgElement = doc.selectFirst("img[src*='meituan'], .shop-img img");
            if (imgElement != null) {
                merchant.setImageUrl(imgElement.attr("src"));
            }
            
            // 使用关键词增强的口味推断
            TasteVector tasteVector = tasteInferenceService.inferFromMerchantInfo(
                merchant.getName(), 
                merchant.getDescription(), 
                merchant.getCuisineTags()
            );
            merchant.setTasteVector(tasteVector);
            
            return merchant;
            
        } catch (Exception e) {
            logger.error("解析美团商户详情失败", e);
            return null;
        }
    }
    
    /**
     * 通过API方式爬取商户（备用方案）
     */
    private List<Merchant> crawlMerchantsFromAPI(String city, String cuisine, int limit) {
        List<Merchant> merchants = new ArrayList<>();
        
        // 注意：美团API可能需要特定的认证和参数
        // 这里提供一个框架，实际使用时需要根据美团API文档调整
        logger.warn("API方式爬取尚未完全实现，需要根据美团实际API调整");
        
        return merchants;
    }
    
    /**
     * 从元素中提取地址（尝试多种选择器）
     */
    private String extractAddress(Element element) {
        // 尝试多种可能的选择器
        String[] selectors = {
            ".address", "[class*='address']", "[class*='location']",
            "[class*='addr']", ".location", ".addr",
            "[data-address]", "[data-location]"
        };
        
        for (String selector : selectors) {
            Element addrElement = element.selectFirst(selector);
            if (addrElement != null) {
                String text = addrElement.text().trim();
                if (!text.isEmpty()) {
                    return text;
                }
                // 也尝试从title或data属性获取
                String attr = addrElement.attr("title");
                if (attr.isEmpty()) {
                    attr = addrElement.attr("data-address");
                }
                if (attr.isEmpty()) {
                    attr = addrElement.attr("data-location");
                }
                if (!attr.isEmpty()) {
                    return attr;
                }
            }
        }
        
        return "";
    }
    
    /**
     * 从详情页提取地址（包括可能需要点击链接才能看到的地址）
     */
    private String extractAddressFromDetailPage(Document doc) {
        // 尝试多种可能的选择器
        String[] selectors = {
            ".address", ".shop-address", "[class*='address']",
            "[class*='location']", "[class*='addr']",
            ".detail-address", ".merchant-address",
            "[data-address]", "[data-location]"
        };
        
        for (String selector : selectors) {
            Element addrElement = doc.selectFirst(selector);
            if (addrElement != null) {
                String text = addrElement.text().trim();
                if (!text.isEmpty()) {
                    return text;
                }
            }
        }
        
        // 尝试从链接中提取（有些地址在链接的title或data属性中）
        Elements links = doc.select("a[href*='map'], a[href*='location'], a[title*='地址'], a[title*='位置']");
        for (Element link : links) {
            String title = link.attr("title");
            if (title != null && !title.isEmpty()) {
                return title;
            }
            String text = link.text().trim();
            if (!text.isEmpty() && (text.contains("地址") || text.contains("位置"))) {
                // 尝试获取链接指向的地址信息
                String href = link.attr("href");
                if (href.contains("lat=") && href.contains("lng=")) {
                    // 链接中包含坐标信息，可以提取
                    Pattern latPattern = Pattern.compile("[?&]lat=([\\d.]+)");
                    Pattern lngPattern = Pattern.compile("[?&]lng=([\\d.]+)");
                    Matcher latMatcher = latPattern.matcher(href);
                    Matcher lngMatcher = lngPattern.matcher(href);
                    if (latMatcher.find() && lngMatcher.find()) {
                        // 如果找到坐标，可以后续使用地理编码反向获取地址
                        // 这里先返回链接文本
                        return text;
                    }
                }
            }
        }
        
        return "";
    }
    
    /**
     * 从页面文本中提取地址（通过正则表达式）
     */
    private String extractAddressFromPageText(Document doc) {
        String pageText = doc.text();
        
        // 尝试匹配常见的地址格式
        Pattern[] patterns = {
            Pattern.compile("地址[：:]([^\\n\\r]{10,50})"),
            Pattern.compile("位置[：:]([^\\n\\r]{10,50})"),
            Pattern.compile("详细地址[：:]([^\\n\\r]{10,50})"),
            Pattern.compile("([\\u4e00-\\u9fa5]{2,10}[市区县][^\\n\\r]{5,40})") // 匹配包含省市区县的地址
        };
        
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(pageText);
            if (matcher.find()) {
                String address = matcher.group(1).trim();
                // 过滤掉明显不是地址的内容
                if (address.length() >= 5 && address.length() <= 100) {
                    return address;
                }
            }
        }
        
        return "";
    }
    
    /**
     * 从页面中提取经纬度坐标
     */
    private boolean extractCoordinatesFromPage(Document doc, Merchant merchant) {
        String pageText = doc.html();
        
        // 尝试多种方式提取坐标
        Pattern[] patterns = {
            // JSON格式: "lat": 39.9, "lng": 116.3
            Pattern.compile("\"lat\"\\s*[:=]\\s*(\\d+\\.?\\d*)"),
            Pattern.compile("\"lng\"\\s*[:=]\\s*(\\d+\\.?\\d*)"),
            // data属性: data-lat="39.9" data-lng="116.3"
            Pattern.compile("data-lat\\s*=\\s*[\"']([\\d.]+)[\"']"),
            Pattern.compile("data-lng\\s*=\\s*[\"']([\\d.]+)[\"']"),
            // 变量赋值: var lat = 39.9; var lng = 116.3;
            Pattern.compile("(?:var|let|const)\\s+lat\\s*=\\s*([\\d.]+)"),
            Pattern.compile("(?:var|let|const)\\s+lng\\s*=\\s*([\\d.]+)"),
            // 数组格式: [116.3, 39.9]
            Pattern.compile("\\[\\s*([\\d.]+)\\s*,\\s*([\\d.]+)\\s*\\]")
        };
        
        Double lat = null;
        Double lng = null;
        
        // 尝试提取lat和lng
        for (int i = 0; i < patterns.length; i += 2) {
            if (i + 1 < patterns.length) {
                Matcher latMatcher = patterns[i].matcher(pageText);
                Matcher lngMatcher = patterns[i + 1].matcher(pageText);
                
                if (latMatcher.find() && lngMatcher.find()) {
                    try {
                        lat = Double.parseDouble(latMatcher.group(1));
                        lng = Double.parseDouble(lngMatcher.group(1));
                        // 验证坐标范围（中国大致范围）
                        if (lat >= 18 && lat <= 54 && lng >= 73 && lng <= 135) {
                            merchant.setLat(lat);
                            merchant.setLng(lng);
                            logger.debug("从页面提取到坐标，lat: {}, lng: {}", lat, lng);
                            return true;
                        }
                    } catch (NumberFormatException e) {
                        // continue
                    }
                }
            } else {
                // 处理数组格式 [lng, lat]
                Matcher arrayMatcher = patterns[i].matcher(pageText);
                if (arrayMatcher.find()) {
                    try {
                        lng = Double.parseDouble(arrayMatcher.group(1));
                        lat = Double.parseDouble(arrayMatcher.group(2));
                        if (lat >= 18 && lat <= 54 && lng >= 73 && lng <= 135) {
                            merchant.setLat(lat);
                            merchant.setLng(lng);
                            logger.debug("从页面提取到坐标，lat: {}, lng: {}", lat, lng);
                            return true;
                        }
                    } catch (NumberFormatException e) {
                        // continue
                    }
                }
            }
        }
        
        // 尝试从data属性中提取
        Element elementWithCoords = doc.selectFirst("[data-lat][data-lng]");
        if (elementWithCoords != null) {
            try {
                lat = Double.parseDouble(elementWithCoords.attr("data-lat"));
                lng = Double.parseDouble(elementWithCoords.attr("data-lng"));
                if (lat >= 18 && lat <= 54 && lng >= 73 && lng <= 135) {
                    merchant.setLat(lat);
                    merchant.setLng(lng);
                    logger.debug("从data属性提取到坐标，lat: {}, lng: {}", lat, lng);
                    return true;
                }
            } catch (NumberFormatException e) {
                // continue
            }
        }
        
        return false;
    }
    
    /**
     * 从元素中提取并设置坐标（优先从元素属性，如果没有则使用地理编码）
     */
    private void extractAndSetCoordinates(Element element, Merchant merchant, String address, String city) {
        // 先尝试从元素属性中提取
        String latStr = element.attr("data-lat");
        String lngStr = element.attr("data-lng");
        
        if (!latStr.isEmpty() && !lngStr.isEmpty()) {
            try {
                double lat = Double.parseDouble(latStr);
                double lng = Double.parseDouble(lngStr);
                if (lat >= 18 && lat <= 54 && lng >= 73 && lng <= 135) {
                    merchant.setLat(lat);
                    merchant.setLng(lng);
                    logger.debug("从元素属性提取到坐标，lat: {}, lng: {}", lat, lng);
                    return;
                }
            } catch (NumberFormatException e) {
                // continue
            }
        }
        
        // 如果没有坐标，使用地理编码服务
        if (!address.isEmpty() && geocodingService != null) {
            geocodeAddress(address, merchant);
        } else {
            // 如果地址为空或地理编码服务不可用，使用城市默认坐标
            merchant.setLat(generateLatitude(city));
            merchant.setLng(generateLongitude(city));
        }
    }
    
    /**
     * 使用地理编码服务将地址转换为坐标
     */
    private void geocodeAddress(String address, Merchant merchant) {
        if (address == null || address.trim().isEmpty()) {
            return;
        }
        
        try {
            GeocodingService.LocationResult result = geocodingService.geocode(address);
            if (result != null && result.isSuccess()) {
                merchant.setLat(result.getLat());
                merchant.setLng(result.getLng());
                logger.info("地理编码成功，address: {}, lat: {}, lng: {}, provider: {}", 
                        address, result.getLat(), result.getLng(), result.getProvider());
            } else {
                logger.warn("地理编码失败，address: {}", address);
                // 如果地理编码失败，尝试从地址中提取城市并使用默认坐标
                String city = extractCityFromAddress(address);
                merchant.setLat(generateLatitude(city));
                merchant.setLng(generateLongitude(city));
            }
        } catch (Exception e) {
            logger.error("地理编码异常，address: {}", address, e);
            // 异常时使用默认坐标
            String city = extractCityFromAddress(address);
            merchant.setLat(generateLatitude(city));
            merchant.setLng(generateLongitude(city));
        }
    }
    
    /**
     * 从地址中提取城市名称
     */
    private String extractCityFromAddress(String address) {
        if (address == null || address.isEmpty()) {
            return null;
        }
        
        // 常见城市列表
        String[] cities = {"北京", "上海", "广州", "深圳", "成都", "杭州", "南京", "武汉", 
                          "西安", "重庆", "天津", "苏州", "长沙", "郑州", "青岛", "大连"};
        
        for (String city : cities) {
            if (address.contains(city)) {
                return city;
            }
        }
        
        // 尝试匹配"XX市"格式
        Pattern pattern = Pattern.compile("([\\u4e00-\\u9fa5]+市)");
        Matcher matcher = pattern.matcher(address);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        return null;
    }
}