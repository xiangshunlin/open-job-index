package org.openjobs.catalog;
import java.net.URI;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;
import java.io.*;
import static java.nio.charset.StandardCharsets.UTF_8;

// Build one snapshot of job titles, original URLs and structured tags. No source article bodies are stored.
public class Scan {
 static final Path dir=Path.of("data"),file=dir.resolve("state.properties");
 static Properties state=new Properties();
 static String q(String v){
  return "\""+v.replace("\\","\\\\").replace("\"","\\\"").replaceAll("[\\x00-\\x1f]"," ")+"\"";
 }
 static void save()throws Exception{
  Files.createDirectories(dir);Path tmp=dir.resolve("new.tmp");
  try(OutputStream o=Files.newOutputStream(tmp)){state.store(o,"Job catalog");}
  Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
 }
 static void load()throws Exception{
  if(Files.exists(file))try(InputStream in=Files.newInputStream(file)){state.load(in);}
 }
 static String id(String s){return UUID.nameUUIDFromBytes(s.getBytes(UTF_8)).toString();}
 static String encodeJob(int i,String[] r,String[] a,long now,boolean alert){
  String[] names={"name","url","month","org","field","cd","skill","company","block","limit","salary"};
  String[] values={r[0],r[1],r[2],Feed.names[i],a[0],a[1],a[2],a[3],a[4],a[5],a[6]};
  StringBuilder b=new StringBuilder("{\"source\":"+i+",\"found\":"+now+",\"alert\":"+alert);
  for(int j=0;j<names.length;j++)b.append(",").append(q(names[j])).append(":").append(q(values[j]));
  return b.append("}").toString();
 }

 record Page(int index, List<String[]> rows,Map<String,String> bodies){}
 static final ConcurrentMap<String,Semaphore> limits=new ConcurrentHashMap<>();
 static String get(String url)throws Exception{
   Semaphore sem=limits.computeIfAbsent(URI.create(url).getHost(),h->new Semaphore(2,true));
   sem.acquire();
   try{Thread.sleep(650);return Feed.get(url);}finally{sem.release();}
 }
 static Page fetch(int i,long deadline)throws Exception{
   List<String[]> rows;
   try{rows=Feed.parse(i,get(Feed.urls[i]));}
   catch(java.net.SocketTimeoutException|java.net.SocketException temporary){
    if(System.nanoTime()>deadline)throw temporary;
    Thread.sleep(1200);rows=Feed.parse(i,get(Feed.urls[i]));
   }
   Map<String,String> bodies=new HashMap<>();
   int left=4;
   if(i==30)rows.sort(Comparator.comparing(r->!r[0].contains("汇总")));
   if(Feed.detail(i))for(String[] r:rows){
      if(r[2].compareTo(Fit.day(35))<0||state.containsKey("seen."+id(r[1])))continue;
      if(left--==0||System.nanoTime()>deadline)break;
      try{bodies.put(r[1],get(r[1]));}catch(IOException ignored){bodies.put(r[1],"");}
   }
   return new Page(i,rows,bodies);
 }
 static void collect(Page page,long now){
  int i=page.index();counts[i]=page.rows().size();
  boolean init=!state.containsKey("source."+i);
  for(String[] r:page.rows()){
   if(!r[2].matches("20[0-9]{6}")||r[2].compareTo(Fit.day(35))<0||r[2].compareTo(Fit.day(0))>0)continue;
   String k=id(r[1]);
   if(state.containsKey("seen."+k))continue;
   String body=page.bodies().getOrDefault(r[1],"");
   if(Feed.detail(i) && body.isEmpty()){
     if(!page.bodies().containsKey(r[1])){if(init)state.setProperty("initial."+k,r[2]);continue;}
     if(init)state.setProperty("initial."+k,r[2]);
     String retry="retry."+k;
     if(!state.containsKey(retry)){state.setProperty(retry,r[2]);continue;}
   }
   state.remove("retry."+k);
   boolean baseline=init||state.remove("initial."+k)!=null;
   if(i==30&&r[0].contains("汇总")&&!body.isEmpty()){
    for(String[] link:Fit.partners(body,r[2]))record(i,link,link[3],now,baseline);
   }
   if(i==7&&r[0].contains("汇总")&&!body.isEmpty()){
    for(var entry:Fit.splitDigest(body).entrySet()){
      String[] item={entry.getKey(),r[1]+"#item-"+Integer.toHexString(entry.getKey().hashCode()),r[2]};
      record(i,item,entry.getValue(),now,baseline);
    }
   }
   record(i,r,body,now,baseline);
  }
  if(init)state.setProperty("since."+i,Fit.day(1));
  state.setProperty("source."+i,""+now);
 }
 static void record(int i,String[] r,String body,long now,boolean init){
   String k=id(r[1]),d="seen."+k;
   if(state.containsKey(d))return;
   if(r[0].matches("(?s).*(?:@|1[3-9][0-9]{9}|[0-9]{3,4}-[0-9]{7,8}|https?://|[<>]).*"))return;
   String[] a=Fit.analyze(r[0],body,i);
   state.setProperty(d,r[2]);
   if(!a[4].isEmpty()||(!a[5].isEmpty()&&a[5].compareTo(Fit.day(0))<0))return;
   if(i!=30&&a[0].isEmpty()&&a[1].isEmpty()&&a[2].isEmpty()&&a[3].isEmpty()&&!r[0].contains("四川"))return;
   String dupe="title."+id(r[0].replaceAll("\\s+",""));
   if(state.containsKey(dupe))return;
   state.setProperty(dupe,r[2]);
   boolean alert=!init&&r[2].compareTo(state.getProperty("since."+i,Fit.day(0)))>=0;
   int score=(a[0].isEmpty()?0:4)+(a[1].isEmpty()?0:3)+(a[3].isEmpty()?0:2);
   state.setProperty("job."+k,encodeJob(i,r,a,now,alert));
   state.setProperty("sort."+k,r[2]+"-"+score+"-"+now);
   if(!a[5].isEmpty())state.setProperty("until."+k,a[5]);

 }
 static void finish(long now,int good,List<Integer> errors)throws Exception{
  List<String> jobs=new ArrayList<>();
  for(String key:new HashSet<>(state.stringPropertyNames())){
   if((key.startsWith("title.")||key.startsWith("retry.")||key.startsWith("initial."))&&state.getProperty(key).compareTo(Fit.day(45))<0)state.remove(key);
   if(!key.startsWith("seen."))continue;
   String k=key.substring(5);
   if(state.getProperty(key).compareTo(Fit.day(35))<0||state.getProperty("until."+k,"99999999").compareTo(Fit.day(0))<0){
    for(String p:List.of("job.","sort.","until."))state.remove(p+k);
    if(state.getProperty(key).compareTo(Fit.day(45))<0)state.remove(key);
   }else if(state.containsKey("job."+k))jobs.add(k);
  }
  jobs.sort((a,b)->state.getProperty("sort."+b).compareTo(state.getProperty("sort."+a)));
  String rows=jobs.stream().limit(400).map(k->state.getProperty("job."+k)).collect(Collectors.joining(","));
  String out="{\"schema\":1,\"edition\":6,\"total\":"+Feed.urls.length+",\"counts\":"+Arrays.toString(counts)+",\"reasons\":"+reasons+",\"last\":"+now+",\"good\":"+good+",\"failed\":"+errors+",\"jobs\":["+rows+"]}";
  if(good==0)throw new IOException("No valid source. Keeping previous snapshot.");
  if(out.getBytes(UTF_8).length>950000)throw new IOException("Snapshot too large");
  save();Files.writeString(Path.of("jobs.json"),out,UTF_8);
  System.out.println(Instant.now()+" ok="+good+" failed="+errors+" matches="+jobs.size());
 }

 static String reasons="{}";
 static final int[] counts=new int[Feed.urls.length];
 public static void main(String[] args)throws Exception{
   load();
   long now=System.currentTimeMillis(),deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(43);
   ExecutorService pool=Executors.newFixedThreadPool(12,r->{Thread t=new Thread(r);t.setDaemon(true);return t;});
   List<Callable<Page>> tasks=new ArrayList<>();
   for(int n=0;n<Feed.urls.length;n++){int i=n;tasks.add(()->fetch(i,deadline));}
   List<Future<Page>> results=pool.invokeAll(tasks,66,TimeUnit.SECONDS);
   pool.shutdownNow();
   Arrays.fill(counts,-1);
   List<Integer> errors=new ArrayList<>();StringJoiner why=new StringJoiner(",","{","}");
   for(int i=0;i<results.size();i++){
     try{collect(results.get(i).get(),now);}
     catch(ExecutionException|CancellationException x){errors.add(i);String reason=x instanceof CancellationException?"超时":Feed.reason(x.getCause());why.add(q(""+i)+":"+q(reason));System.out.println("Unavailable "+i+" "+Feed.names[i]+" "+reason);}
   }
   reasons=why.toString();finish(now,results.size()-errors.size(),errors);
 }
}
