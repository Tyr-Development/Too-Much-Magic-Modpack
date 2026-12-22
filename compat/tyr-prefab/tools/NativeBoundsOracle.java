import com.google.gson.*;
import com.prefab.structures.base.PositionOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** Offline oracle: executes Prefab 1.0.9 PositionOffset and real MC Direction/BlockPos.
 * No Bootstrap, client/server entry point, registry initialization or world access.
 * Run with pinned Prefab, MC 1.21.1 mapped jar, Gson and MC library classpath.
 */
public final class NativeBoundsOracle {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Direction[] FACINGS = {Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
    private static final BlockPos ORIGIN = new BlockPos(101,80,-203);
    private static JsonObject read(Path path,boolean gzip) throws IOException {
        try (InputStream in=gzip?new GZIPInputStream(Files.newInputStream(path)):Files.newInputStream(path);
             Reader reader=new InputStreamReader(in,StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
    private static PositionOffset offset(JsonObject value) { return JSON.fromJson(value,PositionOffset.class); }
    private static int[] xyz(BlockPos p) { return new int[]{p.getX(),p.getY(),p.getZ()}; }
    private static String classHash(Class<?> type) throws Exception {
        String resource="/"+type.getName().replace('.','/')+".class";
        try(InputStream in=type.getResourceAsStream(resource)) {
            if(in==null)throw new IOException("Native class unavailable: "+resource);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes()));
        }
    }
    private static final class Case {
        final Direction authored,facing;
        final int[] min,max;
        final MessageDigest digest;
        final long[] counts=new long[3];
        long outside;
        Map<String,Object> first;
        Case(JsonObject clear,Direction direction) throws Exception {
            JsonObject shape=clear.getAsJsonObject("shape");
            authored=Direction.valueOf(shape.get("direction").getAsString().toUpperCase(Locale.ROOT));
            facing=direction;
            BlockPos a=offset(clear.getAsJsonObject("startingPosition")).getRelativePosition(ORIGIN,authored,facing);
            // Independently audited native Structure.BuildStructure, exact 1.0.9 binary.
            BlockPos b=a.relative(facing.getCounterClockWise(),shape.get("width").getAsInt()-1)
                .relative(facing.getOpposite(),shape.get("length").getAsInt()-1).above(shape.get("height").getAsInt());
            int[] x=xyz(a),y=xyz(b);min=new int[3];max=new int[3];
            for(int i=0;i<3;i++){min[i]=Math.min(x[i],y[i]);max[i]=Math.max(x[i],y[i]);}
            digest=MessageDigest.getInstance("SHA-256");
        }
        void point(JsonObject value,int kind) {
            int[] p=xyz(offset(value.getAsJsonObject("startingPosition")).getRelativePosition(ORIGIN,authored,facing));
            counts[kind]++;
            digest.update((byte)kind);
            digest.update(ByteBuffer.allocate(12).putInt(p[0]).putInt(p[1]).putInt(p[2]).array());
            if(p[0]<min[0]||p[0]>max[0]||p[1]<min[1]||p[1]>max[1]||p[2]<min[2]||p[2]>max[2]) {
                outside++;
                if(first==null)first=Map.of("kind",kind,"position",p);
            }
        }
        void block(JsonObject value,int kind) {
            point(value,kind);
            if(value.has("subBlock")&&!value.get("subBlock").isJsonNull())block(value.getAsJsonObject("subBlock"),1);
        }
        Map<String,Object> report(String id) {
            Map<String,Object> out=new LinkedHashMap<>();
            out.put("id",id);out.put("facing",facing.getName());out.put("min",min);out.put("max",max);
            out.put("blocks",counts[0]);out.put("sub_blocks",counts[1]);out.put("block_entities",counts[2]);
            out.put("outside",outside);out.put("coordinate_sha256",HexFormat.of().formatHex(digest.digest()));
            if(first!=null)out.put("first_outside",first);
            return out;
        }
    }
    public static void main(String[] args) throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("catalog-directory output.json");
        Path catalog=Path.of(args[0]);
        JsonObject manifest=read(catalog.resolve("houses.json"),false);
        Set<String> ids=new HashSet<>(),files=new HashSet<>();
        List<Map<String,Object>> cases=new ArrayList<>();
        long failed=0;
        for(JsonElement item:manifest.getAsJsonArray("houses")) {
            JsonObject entry=item.getAsJsonObject();
            String id=entry.get("id").getAsString(),file=entry.get("file").getAsString();
            if(!ids.add(id)||!files.add(file)||!Path.of(file).getFileName().toString().equals(file))
                throw new IllegalArgumentException("Duplicate or unsafe native asset");
            JsonObject nativeAsset=read(catalog.resolve(file),true);
            for(Direction facing:FACINGS) {
                Case check=new Case(nativeAsset.getAsJsonObject("clearSpace"),facing);
                for(JsonElement block:nativeAsset.getAsJsonArray("blocks"))check.block(block.getAsJsonObject(),0);
                for(JsonElement tile:nativeAsset.getAsJsonArray("tileEntities"))check.point(tile.getAsJsonObject(),2);
                if(check.outside>0)failed++;
                cases.add(check.report(id));
            }
        }
        if(ids.isEmpty())throw new IllegalArgumentException("Empty catalog");
        Map<String,Object> report=new LinkedHashMap<>();
        report.put("oracle","Actual native Prefab PositionOffset + MC Direction/BlockPos; no world");
        report.put("position_offset_class_sha256",classHash(PositionOffset.class));
        report.put("direction_class_sha256",classHash(Direction.class));
        report.put("block_pos_class_sha256",classHash(BlockPos.class));
        report.put("houses",ids.size());report.put("cases",cases);report.put("failed_cases",failed);
        Files.writeString(Path.of(args[1]),JSON.toJson(report)+"\n",StandardCharsets.UTF_8);
        System.out.println("Native oracle: "+ids.size()+" houses, "+cases.size()+" orientations, "+failed+" rejected cases");
        if(failed>0)System.exit(2);
    }
}
