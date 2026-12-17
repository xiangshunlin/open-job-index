package org.openjobs.catalog;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
public final class Feed {
 static final String[] urls={"https://imde.cas.cn/rczp/","https://itpcas.cas.cn/new_zp/index.html","https://www.cma.gov.cn/zfxxgk/gknr/rsxx/zpxx/","https://nieer.cas.cn/tzgg/index.html","https://cwrh.scu.edu.cn/xsyd/zpxx.htm","https://scnrig.com.cn/news2.aspx?t=31","https://scnrig.com.cn/news2.aspx?t=32","https://yan.sicau.edu.cn/jygz/jyxx.htm","https://www.chng.com.cn/list_zpxx/-/article/cQQKaBtwslFy/list/23524.html","https://www.crec.cn/web/rlzy65/rczp11/index.html","https://www.yingjiesheng.com/chengdu/","https://zhiwei.yingjiesheng.com/cehui/chengdu/","https://zhiwei.yingjiesheng.com/shuili/chengdu/","https://zhiwei.yingjiesheng.com/shejiyuan/chengdu/","https://www.yingjiesheng.com/zhuanye/cehui/","https://www.yingjiesheng.com/zhuanye/shuili/","https://www.yingjiesheng.com/zhuanye/dili/","https://www.91wllm.cn/campusUnion","https://www.91wllm.cn/campusUnion?keyword=%E6%88%90%E9%83%BD","https://www.91wllm.cn/campusUnion?keyword=%E8%AE%BE%E8%AE%A1%E9%99%A2","https://www.91wllm.cn/campusUnion?keyword=%E6%B5%8B%E7%BB%98","https://www.91wllm.cn/campusUnion?keyword=%E6%B0%B4%E5%88%A9","https://www.91wllm.cn/campusUnion?keyword=%E7%94%B5%E5%BB%BA","https://www.91wllm.cn/campusUnion?keyword=%E9%81%A5%E6%84%9F","https://www.91wllm.cn/campusUnion?keyword=%E6%B0%94%E8%B1%A1","https://www.91wllm.cn/campusUnion?keyword=%E5%9C%B0%E8%B4%A8","https://www.91wllm.cn/campusUnion?keyword=%E5%8B%98%E6%B5%8B","https://www.91wllm.cn/campusUnion?keyword=%E5%9B%9B%E5%B7%9D","https://www.91wllm.cn/campusUnion?keyword=%E5%9B%BD%E4%BC%81"};
 static final Pattern link=Pattern.compile("<a\\s[^>]*?href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>",34);
 static final Pattern dated=Pattern.compile("/(20[0-9]{4})/t(20[0-9]{6})_[0-9]+\\.s?html?$");
 static final Pattern jobs=Pattern.compile("招聘|就业信息汇总|招募|诚聘|应聘|选聘|招收|引进");
 static final Pattern skip=Pattern.compile("已截止|结果|公示|面试|递补|考试成绩|资格复审|复试|附件材料下载|录用|体检|取消|拟聘|高层次|海外优|博士后|管理工作人员|人事人才|考试说明|笔试|辅导员|行政助理|教师招聘|财务|驻村");
 static final String[] names={"成都山地所","青藏高原所","中国气象局","西北研究院","川大水电 · 设计院","川资集团 · 人力","川资集团 · 公告","川农大 · 就业","中国华能","中国中铁","应届生 · 成都综合","应届生 · 成都测绘","应届生 · 成都水利","应届生 · 成都设计院","应届生 · 测绘类","应届生 · 水利类","应届生 · 地理类","湖北 24365 · 综合","湖北 24365 · 成都","湖北 24365 · 设计院","湖北 24365 · 测绘","湖北 24365 · 水利","湖北 24365 · 电建","湖北 24365 · 遥感","湖北 24365 · 气象","湖北 24365 · 地质","湖北 24365 · 勘测","湖北 24365 · 四川","湖北 24365 · 国企"};
 static final Pattern sc=Pattern.compile("<p class=\"txt\">(.*?)</p>\\s*</div>\\s*<span class=\"time f18\">(.*?)</span>\\s*<a\\s+href=\"(infoList.aspx[^\"]+)\"",34);
 static final Pattern hn=Pattern.compile("news-index\">(\\d+)</div>\\s*<div class=\"news-date\">(\\d+-\\d+)</div>.{1,180}?href='(/detail_zpxx/[^']+)'[^>]*>\\s*<p class=\"news-title\">(.*?)</p>",34);
 static final Pattern date=Pattern.compile("(20\\d\\d)[-/年](\\d\\d)[-/月](\\d\\d)日?");
 static String text(String s){return s.replaceAll("(?is)<(script|style|noscript)\\b[^>]*>.*?</\\1>"," ").replaceAll("<[^>]*>"," ").replace("&nbsp;"," ").replace("&amp;","&").replaceAll("[\\s　]+"," ").trim();}
 static boolean valid(int i, URI u){
  URI base=URI.create(urls[i]);if(!"https".equals(u.getScheme())||!base.getAuthority().equals(u.getAuthority()))return false;
  String p=u.getPath();
  if(i<4)return p.startsWith(base.resolve(".").getPath())&&dated.matcher(p).find();
  if(i==4||i==7)return p.matches("/info/"+(i==4?1079:1038)+"/\\d+\\.htm");
  if(i==5||i==6)return "/infoList.aspx".equals(p)&&u.getQuery()!=null&&u.getQuery().matches("t=3[12]&id=\\d+");
  if(i==8)return p.startsWith("/detail_zpxx/");
  return p.matches("/web/rlzy65/rczp11/20\\d+/index.html");
 }
 static List<String[]> parse(int i,String body)throws Exception{
  if(i>=10)return boards(i,body);
  URI base=new URI(urls[i]); Matcher m=(i==5||i==6?sc:i==8?hn:link).matcher(body);
  List<String[]> out=new ArrayList<>(); Set<String> seen=new HashSet<>();
  int validLinks=0;
  while(m.find()&&out.size()<40){
   String path,title,d="";
   if(i==5||i==6){title=text(m.group(1));path=m.group(3);d=m.group(2).replace("/","");}
   else if(i==8){title=text(m.group(4));path=m.group(3);d=m.group(2).replace("-","")+String.format(Locale.ROOT,"%02d",Integer.parseInt(m.group(1)));}
   else{path=m.group(1);title=text(m.group(2));}
   URI u;try{u=base.resolve(path.replace("&amp;","&")).normalize();}catch(Exception bad){continue;}
   if(!valid(i,u))continue;
   validLinks++;
   if(i<4){Matcher dt=dated.matcher(u.getPath());if(dt.find())d=dt.group(2);}
   if(i==9)d=u.getPath().split("/")[4].substring(0,8);
   if(i==4||i==7){Matcher dt=date.matcher(title);if(dt.find()){d=dt.group(1)+dt.group(2)+dt.group(3);title=dt.replaceFirst("").trim();}}
   if(title.length()>160||!jobs.matcher(title).find()||skip.matcher(title).find()||!seen.add(u.toString()))continue;
   out.add(new String[]{title,u.toString(),d});
  }
  if(validLinks==0)throw new IOException("List structure changed");
  return out;
 }
 static String decode(byte[] b){
  String first=new String(b,0,Math.min(b.length,2000),java.nio.charset.StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
  String s=new String(b,java.nio.charset.StandardCharsets.UTF_8);
  if(first.matches("(?s).*charset\\s*=\\s*['\"]?gb.*")||s.indexOf('\ufffd')>=0&&s.indexOf('招')<0)return new String(b,java.nio.charset.Charset.forName("GB18030"));
  return s;
 }
 static List<String[]> boards(int i,String h)throws Exception{
  boolean y=i<17;
  List<String[]> out=new ArrayList<>();Set<String> seen=new HashSet<>();
  String[] parts=h.split(y?"(?i)</tr>":"(?i)</ul>");
  int candidates=0;
  for(String block:parts){
   if(y&&!block.contains("jobli")||!y&&!block.contains("/campusUnion/view/id/"))continue;
   if(y)block=block.substring(block.lastIndexOf("jobli"));
   Matcher links=link.matcher(block);
   String u="",t="";
   while(links.find()){
    String path=links.group(1);
    if(y&&path.matches("(?:(?:https?:)?//www\\.yingjiesheng\\.com)?/job-[0-9-]+\\.html"))path="https://www.yingjiesheng.com"+path.substring(path.lastIndexOf('/'));
    else if(!y&&path.matches("(?:https://www\\.91wllm\\.cn)?/campusUnion/view/id/\\d+(?:/mark/\\d+)?"))path="https://www.91wllm.cn"+path.substring(path.indexOf("/campusUnion"));
    else continue;
    if(u.isEmpty())u=path;
    if(path.equals(u))t=(t+" "+text(links.group(2))).trim();
   }
   Matcher dm=date.matcher(block);
   if(u.isEmpty()||!dm.find())continue;
   candidates++;
   if(t.length()<3||t.length()>190||skip.matcher(t).find()||!seen.add(u))continue;
   if(y&&!t.contains("成都")&&block.matches("(?s).*<span>[^<]*成都[^<]*</span>.*"))t+="（含成都）";
   out.add(new String[]{t,u,dm.group(1)+dm.group(2)+dm.group(3)});
  }
  if(candidates==0&&!(h.contains("暂无数据")&&(h.contains("招聘公告")||h.contains("该专业暂无数据"))))throw new IOException("List unavailable");
  return out;
 }
 static InputStream body(HttpURLConnection c)throws IOException{
  BufferedInputStream in=new BufferedInputStream(c.getInputStream());
  in.mark(2);int a=in.read(),b=in.read();in.reset();
  if(a==31&&b==139)return new java.util.zip.GZIPInputStream(in);
  return in;
 }
 static String get(String url)throws Exception{return get(url,2);}
 static String get(String url,int redirects)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(9000);
  try{
   int status=c.getResponseCode();
   if(redirects>0&&(status==301||status==302||status==303||status==307||status==308)){
    URI base=URI.create(url),next=base.resolve(c.getHeaderField("Location"));
    if(!"https".equals(next.getScheme())||!base.getAuthority().equals(next.getAuthority()))throw new IOException();
    c.disconnect();
    return get(next.toString(),redirects-1);
   }
   if(status!=200)throw new IOException("HTTP "+status);
   try(InputStream s=body(c);ByteArrayOutputStream b=new ByteArrayOutputStream()){
   byte[] z=new byte[8192];int n;
   while((n=s.read(z))>=0){b.write(z,0,n);if(b.size()>1500000)throw new IOException();}
   String h=decode(b.toByteArray()); if(c.getResponseCode()!=200)throw new IOException();
   return h;
   }
  }finally{c.disconnect();}
 }
}
