package com.foodfinda.map;

import com.foodfinda.models.Location;
import java.util.*;

public final class DijkstraRouter {
    public record Route(List<Location> cells, int totalDistanceMeters, boolean reachable) { }
    private record Node(Location location, int distanceMeters) { }
    private static final List<int[]> DIRS = List.of(new int[]{0,-1}, new int[]{-1,0}, new int[]{1,0}, new int[]{0,1});
    public Route route(GridMap grid, Location start, Location goal) {
        if (!grid.walkable(start) || !grid.walkable(goal)) return new Route(List.of(), Integer.MAX_VALUE, false);
        Map<Location,Integer> dist = new HashMap<>(); Map<Location,Location> prev = new HashMap<>();
        PriorityQueue<Node> q = new PriorityQueue<>(Comparator.comparingInt(Node::distanceMeters).thenComparingInt(n->n.location.y()).thenComparingInt(n->n.location.x()));
        dist.put(start,0); q.add(new Node(start,0));
        while (!q.isEmpty()) {
            Node n=q.remove(); if (n.distanceMeters != dist.getOrDefault(n.location,Integer.MAX_VALUE)) continue;
            if (n.location.equals(goal)) break;
            for (int[] d:DIRS) { Location v=new Location(n.location.x()+d[0],n.location.y()+d[1]); if(!grid.canTravel(n.location,v))continue;
                int nd=n.distanceMeters+grid.edgeDistanceMeters(n.location,v); if(nd<dist.getOrDefault(v,Integer.MAX_VALUE)){dist.put(v,nd);prev.put(v,n.location);q.add(new Node(v,nd));}
            }
        }
        if (!dist.containsKey(goal)) return new Route(List.of(),Integer.MAX_VALUE,false);
        ArrayList<Location> path=new ArrayList<>(); for(Location at=goal;at!=null;at=prev.get(at)){path.add(at);if(at.equals(start))break;}
        Collections.reverse(path); return new Route(List.copyOf(path),dist.get(goal),true);
    }
}
