package usa.liez;

import java.util.ArrayList;
import java.util.List;

public class Region {
   String owner;
   int x;
   int y;
   int z;
   String world;
   int radius;
   List<String> members;

   public Region(String owner, int x, int y, int z, String world, int radius) {
      this.owner = owner;
      this.x = x;
      this.y = y;
      this.z = z;
      this.world = world;
      this.radius = radius;
      this.members = new ArrayList();
   }

   public Region(String owner, int x, int y, int z, String world, int radius, List<String> members) {
      this.owner = owner;
      this.x = x;
      this.y = y;
      this.z = z;
      this.world = world;
      this.radius = radius;
      this.members = members;
   }

   public boolean isInRegion(int x, int y, int z, String world) {
      return this.world.equals(world) && Math.abs(this.x - x) <= this.radius && Math.abs(this.y - y) <= this.radius && Math.abs(this.z - z) <= this.radius;
   }
}
