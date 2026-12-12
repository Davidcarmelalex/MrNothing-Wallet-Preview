package tech.mrnothing.walletpreview;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.*;
final class ReadOnlyBalancesTest {
 static void yes(boolean b){if(!b)throw new AssertionError();}
 static void fails(Throwing action) throws Exception {try{action.run();}catch(IOException ok){return;}throw new AssertionError("should fail");}
 interface Throwing {void run() throws Exception;}
 static String net(String u,String m,String p) throws Exception {
  HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
  try{
   c.setRequestMethod("POST");c.setDoOutput(true);c.setInstanceFollowRedirects(false);c.setConnectTimeout(2800);c.setReadTimeout(3300);c.setRequestProperty("Content-Type","application/json");
   try(var os=c.getOutputStream()){os.write(("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\""+m+"\",\"params\":"+p+"}").getBytes(StandardCharsets.UTF_8));}
   if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());
   try(var in=c.getInputStream()){
    String data=new String(in.readNBytes(65536),StandardCharsets.UTF_8);
    Matcher result=Pattern.compile("\"result\"\\s*:\\s*\"(0x[0-9a-fA-F]{1,64})\"").matcher(data);
    if(!result.find())throw new IOException("No hex result");return result.group(1);
   }
  }finally{c.disconnect();}
 }
 public static void main(String[] a) throws Exception{
  List<String> calls=new ArrayList<>();
  String[] endpoints={"down","wrong-chain","good"};
  String value=ReadOnlyBalances.read(endpoints,8453,"eth_getBalance","[]",(url,m,p)->{
   calls.add(url+":"+m);
   if(url.equals("down"))throw new IOException("HTTP 403");
   if(url.equals("wrong-chain"))return "0x1";
   return m.equals("eth_chainId")?"0x2105":"0x0";
  });
  yes(value.equals("0x0"));
  yes(ReadOnlyBalances.format(value,18,"ETH").equals("0 ETH"));
  yes(ReadOnlyBalances.format("0x1",18,"ETH").equals("<0.000001 ETH"));
  yes(!calls.contains("wrong-chain:eth_getBalance"));
  yes(calls.size()==4);
  fails(()->ReadOnlyBalances.read(new String[]{"one"},8453,"eth_call","[]",(u,m,p)->m.equals("eth_chainId")?"0x2105":"0x"));
  fails(()->ReadOnlyBalances.read(new String[]{"one"},8453,"eth_getBalance","[]",(u,m,p)->{throw new java.net.SocketTimeoutException();}));
  fails(()->ReadOnlyBalances.read(new String[]{"one"},8453,"eth_sendTransaction","[]",(u,m,p)->{throw new AssertionError("must not call transport");}));
  yes(ReadOnlyBalances.UNAVAILABLE.equals("Unavailable"));
  System.out.println("PASS mocked 403→fallback, wrong-chain blocked, genuine zero, small positive, malformed result, timeout and non-read methods rejected.");
  if (a.length>0){
   String addr="0x29E0b423F975dFe598105b80b3cc7e20359E8826";
   String mrn="0xbd4dbDC7Fbb67120299aA610E1f38db3B7ECab02";
   String usdc="0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913";
   List<String> liveCalls=new ArrayList<>();
   ReadOnlyBalances.Rpc tracked=(u,m,p)->{liveCalls.add(u+":"+m);if(u.equals(ReadOnlyBalances.BASE_ENDPOINTS[0]))throw new IOException("Simulated primary outage");return net(u,m,p);};
   java.util.function.Function<String,String> args=(token)->"[{\"to\":\""+token+"\",\"data\":\"0x70a08231000000000000000000000000"+addr.substring(2)+"\"},\"latest\"]";
   String bal=ReadOnlyBalances.read(ReadOnlyBalances.BASE_ENDPOINTS,8453,"eth_getBalance","[\""+addr+"\",\"latest\"]",tracked);
   String token=ReadOnlyBalances.read(ReadOnlyBalances.BASE_ENDPOINTS,8453,"eth_call",args.apply(mrn),tracked);
   String usd=ReadOnlyBalances.read(ReadOnlyBalances.BASE_ENDPOINTS,8453,"eth_call",args.apply(usdc),tracked);
   yes(ReadOnlyBalances.hex(token).signum()>0);yes(ReadOnlyBalances.hex(bal).signum()>=0);
   yes(liveCalls.stream().anyMatch(x->x.startsWith(ReadOnlyBalances.BASE_ENDPOINTS[1]+":eth_call")));
   System.out.println("PASS live fallback Base fixture: "+ReadOnlyBalances.format(token,18,"MRN")+", "+ReadOnlyBalances.format(bal,18,"ETH")+", "+ReadOnlyBalances.format(usd,6,"USDC")+"; distinct endpoints used "+liveCalls.stream().map(x->x.substring(0,x.lastIndexOf(':'))).distinct().count());
  }
 }
}
