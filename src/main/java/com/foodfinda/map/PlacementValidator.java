package com.foodfinda.map;

import com.foodfinda.models.Location;
import java.util.*;

public final class PlacementValidator {
    public boolean isAdjacent(Location a, Location b) { return chebyshev(a,b)<=1; }
    public int chebyshev(Location a, Location b) { return Math.max(Math.abs(a.x()-b.x()),Math.abs(a.y()-b.y())); }
    public String validateDropoff(Location p, GridMap grid, List<Location> restaurants, List<Location> riderLocations, List<Location> activeDropoffs) {
        return validateDropoff(p, grid, restaurants, riderLocations, activeDropoffs, false);
    }
    public String validateDropoff(Location p, GridMap grid, List<Location> restaurants, List<Location> riderLocations, List<Location> activeDropoffs, boolean allowSharedDropoff) {
        if(!grid.inBounds(p)) return "Choose a node inside the map.";
        if(!grid.walkable(p)) return "That node is blocked. Choose an open node.";
        if(restaurants.contains(p)) return "That node is occupied by a restaurant.";
        if(riderLocations.contains(p)) return "That node is occupied by a rider.";
        for(int i=0;i<restaurants.size();i++) if(isAdjacent(p,restaurants.get(i))) return "Too close to "+DemoMapLayout.RESTAURANT_NAMES.get(i)+". Leave one empty node around it.";
        for(int i=0;i<riderLocations.size();i++) if(isAdjacent(p,riderLocations.get(i))) return "Too close to rider "+DemoMapLayout.RIDER_NAMES.get(i)+".";
        if(activeDropoffs.contains(p) && !allowSharedDropoff) return "That node already has another delivery drop-off.";
        if(activeDropoffs.stream().anyMatch(d->!d.equals(p)&&isAdjacent(p,d))) return "Too close to another delivery drop-off.";
        return null;
    }
    public void validateDemoLayout(GridMap grid, DijkstraRouter router) {
        ArrayList<Location> all=new ArrayList<>(); all.addAll(DemoMapLayout.RESTAURANTS);all.addAll(DemoMapLayout.RIDERS);all.addAll(DemoMapLayout.DROPOFFS);
        for(int i=0;i<all.size();i++){Location a=all.get(i);if(!grid.walkable(a))throw new IllegalStateException("Demo anchor is blocked: "+a);if(i<3&&grid.terrain(a)!=GridMap.Terrain.ROAD)throw new IllegalStateException("Restaurant must be on ROAD: "+a);for(int j=0;j<i;j++)if(chebyshev(a,all.get(j))<2)throw new IllegalStateException("Demo anchors are adjacent: "+all.get(j)+" and "+a);}
        for(Location p:all)if(!router.route(grid,DemoMapLayout.RESTAURANTS.get(0),p).reachable())throw new IllegalStateException("Demo anchor is unreachable: "+p);
        for(Location d:DemoMapLayout.DROPOFFS)for(Location r:DemoMapLayout.RESTAURANTS)if(!router.route(grid,r,d).reachable())throw new IllegalStateException("Drop-off "+d+" cannot be reached from restaurant "+r);
        boolean[][] seen=new boolean[GridMap.ROWS][GridMap.COLS];ArrayDeque<Location> todo=new ArrayDeque<>();todo.add(DemoMapLayout.RESTAURANTS.get(0));seen[2][3]=true;
        while(!todo.isEmpty()){Location p=todo.remove();for(int[]v:new int[][]{{0,-1},{-1,0},{1,0},{0,1}}){Location n=new Location(p.x()+v[0],p.y()+v[1]);if(grid.walkable(n)&&!seen[n.y()][n.x()]){seen[n.y()][n.x()]=true;todo.add(n);}}}
        for(int y=0;y<GridMap.ROWS;y++)for(int x=0;x<GridMap.COLS;x++)if(grid.walkable(new Location(x,y))&&!seen[y][x])throw new IllegalStateException("Walkable map cells are disconnected at ("+x+", "+y+")");
    }
}
