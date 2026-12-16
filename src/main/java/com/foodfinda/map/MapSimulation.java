package com.foodfinda.map;

import com.foodfinda.algorithms.OrderPriority;
import com.foodfinda.models.*;
import java.time.LocalDateTime;
import java.util.*;

public final class MapSimulation {
    public static final int DEFAULT_DISPATCH_WINDOW_SECONDS=10;
    private static final double RIDER_SPEED_METERS_PER_SECOND=300.0;
    private final GridMap grid=new GridMap(); private final DijkstraRouter router=new DijkstraRouter(); private final PlacementValidator validator=new PlacementValidator();
    private final List<Restaurant> restaurants=new ArrayList<>(); private final List<RiderAgent> riders=new ArrayList<>(); private final List<FoodOrder> orders=new ArrayList<>();
    private final Map<Integer,FoodOrder> byId=new HashMap<>(); private final PriorityQueue<FoodOrder> pending=new PriorityQueue<>(OrderPriority.comparator());
    private final Map<FoodOrder,Integer> pendingSince=new HashMap<>(),deadlines=new HashMap<>();
    private final ArrayDeque<String> events=new ArrayDeque<>(); private final List<Runnable> listeners=new ArrayList<>();
    private final List<Location> dropoffs=new ArrayList<>(DemoMapLayout.DROPOFFS);
    private int tickCount,nextId=1001,dispatchWindowSeconds=DEFAULT_DISPATCH_WINDOW_SECONDS;
    private record Stop(Location at,FoodOrder order,boolean pickup){ }
    private record Plan(List<Stop> stops,int distanceMeters,Map<FoodOrder,Integer> completionSeconds,double score){ }
    private record Assignment(RiderAgent rider,Plan plan,int addedDistanceMeters,double score){ }
    public MapSimulation(){validator.validateDemoLayout(grid,router);for(int i=0;i<3;i++)restaurants.add(new Restaurant(DemoMapLayout.RESTAURANT_NAMES.get(i),DemoMapLayout.RESTAURANTS.get(i)));for(int i=0;i<4;i++){RiderAgent r=new RiderAgent(new Rider(DemoMapLayout.RIDER_NAMES.get(i),DemoMapLayout.RIDERS.get(i)));r.station=DemoMapLayout.HUB_STAGING.get(i);riders.add(r);}}
    public GridMap grid(){return grid;} public List<RiderAgent> riders(){return List.copyOf(riders);} public List<FoodOrder> orders(){return List.copyOf(orders);} public List<String> restaurantNames(){return restaurants.stream().map(Restaurant::name).toList();} public List<Restaurant> restaurants(){return List.copyOf(restaurants);} public List<Location> dropoffs(){return List.copyOf(dropoffs);}
    public String moveAnchor(String type,int index,Location destination){
        Objects.requireNonNull(destination,"destination");
        if(!grid.inBounds(destination)||!grid.walkable(destination))return "Choose an open road node.";
        if(type==null)return "Choose a restaurant, rider, or home marker.";
        if(type.equals("home")&&(index<0||index>=dropoffs.size())||type.equals("restaurant")&&(index<0||index>=restaurants.size())||type.equals("rider")&&(index<0||index>=riders.size())||!type.equals("home")&&!type.equals("restaurant")&&!type.equals("rider"))return "That map marker cannot be moved.";
        List<Location> occupied=new ArrayList<>(); restaurants.forEach(r->occupied.add(r.location())); riders.forEach(r->occupied.add(r.location())); occupied.addAll(dropoffs); occupied.addAll(activeDropoffs());
        Location origin;
        if(type.equals("home")){origin=dropoffs.get(index);}
        else if(type.equals("restaurant")){if(orders.stream().anyMatch(o->o.getRestaurant().name().equals(restaurants.get(index).name())&&o.getStatus()!=OrderStatus.DELIVERED&&o.getStatus()!=OrderStatus.CANCELLED))return "This restaurant has an active order.";origin=restaurants.get(index).location();}
        else {RiderAgent rider=riders.get(index);if(rider.phase()!=RiderAgent.Phase.IDLE)return "A rider with an active delivery cannot be moved.";origin=rider.location();}
        if(origin.equals(destination))return null;
        if(occupied.contains(destination))return "That node is already occupied.";
        if(type.equals("home")){dropoffs.set(index,destination);}
        else if(type.equals("restaurant")){Restaurant old=restaurants.get(index);restaurants.set(index,new Restaurant(old.id(),old.name(),old.category(),old.address(),old.available(),old.rating(),destination));}
        else {RiderAgent rider=riders.get(index);rider.rider().setLocation(destination);rider.previousLocation=destination;rider.station=destination;}
        notifyListeners();return null;
    }
    /** Randomly relocates homes, idle riders, and restaurants without active orders. */
    public int randomizeAnchors(){
        List<String> movableTypes=new ArrayList<>();
        List<Integer> movableIndexes=new ArrayList<>();
        List<Location> fixed=new ArrayList<>(activeDropoffs());
        fixed.add(DemoMapLayout.HUB);
        fixed.addAll(DemoMapLayout.HUB_STAGING);
        for(int i=0;i<restaurants.size();i++){
            final String name=restaurants.get(i).name();
            boolean active=orders.stream().anyMatch(o->o.getRestaurant().name().equals(name)
                    &&o.getStatus()!=OrderStatus.DELIVERED&&o.getStatus()!=OrderStatus.CANCELLED);
            if(active)fixed.add(restaurants.get(i).location());
            else{movableTypes.add("restaurant");movableIndexes.add(i);}
        }
        for(int i=0;i<riders.size();i++){
            RiderAgent rider=riders.get(i);
            if(rider.phase()==RiderAgent.Phase.IDLE){movableTypes.add("rider");movableIndexes.add(i);}
            else{fixed.add(rider.location());fixed.add(rider.station());}
        }
        for(int i=0;i<dropoffs.size();i++){movableTypes.add("home");movableIndexes.add(i);}

        List<Location> candidates=new ArrayList<>();
        for(int y=0;y<GridMap.ROWS;y++)for(int x=0;x<GridMap.COLS;x++){
            Location p=new Location(x,y);
            if(grid.walkable(p)&&!fixed.contains(p))candidates.add(p);
        }
        if(candidates.size()<movableTypes.size())return 0;
        List<Location> occupied=new ArrayList<>(fixed);
        List<Location> restaurantLocations=restaurants.stream().filter(r->fixed.contains(r.location()))
                .map(Restaurant::location).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        List<Location> destinations=new ArrayList<>();
        for(int i=0;i<movableTypes.size();i++){
            String type=movableTypes.get(i);
            List<Location> shuffled=new ArrayList<>(candidates);Collections.shuffle(shuffled);
            Location destination=shuffled.stream().filter(p->!occupied.contains(p))
                    .filter(p->activeDropoffs().stream().noneMatch(d->new PlacementValidator().isAdjacent(p,d)))
                    .filter(p->!type.equals("restaurant")||grid.terrain(p)==GridMap.Terrain.ROAD
                            &&restaurantLocations.stream().noneMatch(r->new PlacementValidator().isAdjacent(p,r)))
                    .filter(p->!type.equals("home")||restaurantLocations.stream()
                            .noneMatch(r->new PlacementValidator().isAdjacent(p,r)))
                    .findFirst().orElse(null);
            if(destination==null)return 0;
            occupied.add(destination);destinations.add(destination);
            if(type.equals("restaurant"))restaurantLocations.add(destination);
        }
        for(int i=0;i<movableTypes.size();i++){
            String type=movableTypes.get(i);int index=movableIndexes.get(i);Location destination=destinations.get(i);
            if(type.equals("home"))dropoffs.set(index,destination);
            else if(type.equals("restaurant")){
                Restaurant old=restaurants.get(index);
                restaurants.set(index,new Restaurant(old.id(),old.name(),old.category(),old.address(),old.available(),old.rating(),destination));
            }else{
                RiderAgent rider=riders.get(index);
                rider.rider().setLocation(destination);rider.previousLocation=destination;rider.station=destination;
            }
        }
        notifyListeners();
        return movableTypes.size();
    }
    public List<Location> activeDropoffs(){return orders.stream().filter(o->o.getStatus()!=OrderStatus.DELIVERED&&o.getStatus()!=OrderStatus.CANCELLED).map(FoodOrder::getDeliveryLocation).toList();}
    public int tickCount(){return tickCount;} public int dispatchWindowSeconds(){return dispatchWindowSeconds;}
    public void setDispatchWindowSeconds(int seconds){if(seconds<0)throw new IllegalArgumentException("Dispatch window cannot be negative.");dispatchWindowSeconds=seconds;dispatch();notifyListeners();}
    public boolean waitingForDispatch(FoodOrder order){return pendingSince.containsKey(order);}
    public int dispatchSecondsRemaining(FoodOrder order){Integer since=pendingSince.get(order);return since==null?0:Math.max(0,dispatchWindowSeconds-(tickCount-since));}
    public List<String> recentEvents(){return List.copyOf(events);} public void addChangeListener(Runnable l){listeners.add(l);}
    public Optional<FoodOrder> order(int id){return Optional.ofNullable(byId.get(id));} public Optional<String> statusOf(int id){return order(id).map(o->o.getStatus().name());}
    public String validateDropoff(Location p,String restaurant){return validateDropoff(p,restaurant,false);}
    public String validateDropoff(Location p,String restaurant,boolean allowSharedDropoff){Restaurant selected=findRestaurant(restaurant);String error=validator.validateDropoff(p,grid,restaurants.stream().map(Restaurant::location).toList(),activeDropoffs(),allowSharedDropoff);if(error!=null)return error;if(!router.route(grid,selected.location(),p).reachable())return "That cell cannot be reached from "+selected.name()+".";return null;}
    public Location nextValidDropoff(String name){Restaurant r=findRestaurant(name);for(int y=0;y<GridMap.ROWS;y++)for(int x=0;x<GridMap.COLS;x++){Location p=new Location(x,y);String error=validator.validateDropoff(p,grid,restaurants.stream().map(Restaurant::location).toList(),activeDropoffs());if(error==null&&router.route(grid,r.location(),p).reachable())return p;}throw new IllegalStateException("No valid reachable drop-off cells remain.");}
    public FoodOrder placeOrder(String name,String item,Location dropoff,boolean urgent){return placeOrder("Customer",name,item,dropoff,urgent);}
    public FoodOrder placeOrder(String customer,String name,String item,Location dropoff,boolean urgent){return placeOrder(customer,name,item,dropoff,urgent,false);}
    public FoodOrder placeOrder(String customer,String name,String item,Location dropoff,boolean urgent,boolean allowSharedDropoff){Restaurant restaurant=findRestaurant(name);String error=validator.validateDropoff(dropoff,grid,restaurants.stream().map(Restaurant::location).toList(),activeDropoffs(),allowSharedDropoff);if(error!=null)throw new IllegalArgumentException(error);if(!router.route(grid,restaurant.location(),dropoff).reachable())throw new IllegalArgumentException("That cell cannot be reached from "+name+".");FoodOrder o=create(customer,restaurant,item,dropoff,urgent);pending.add(o);pendingSince.put(o,tickCount);deadlines.put(o,estimateDeadline(o));log("Order #"+o.getId()+(urgent?" urgent":"")+" waiting for dispatch");dispatch();notifyListeners();return o;}
    private FoodOrder create(String customer,Restaurant r,String item,Location d,boolean urgent){int id=nextId++;FoodOrder o=new FoodOrder(id,customer,r,d,item,urgent,LocalDateTime.now());orders.add(o);byId.put(id,o);return o;}
    private int estimateDeadline(FoodOrder order){
        Location restaurant=order.getRestaurant().location();
        Location nearestRider=riders.stream().map(RiderAgent::location)
                .min(Comparator.comparingInt(p->router.route(grid,p,restaurant).totalDistanceMeters()))
                .orElse(restaurant);
        List<Location> pickupPath=router.route(grid,nearestRider,restaurant).cells();
        List<Location> deliveryPath=router.route(grid,restaurant,order.getDeliveryLocation()).cells();
        int pickupSeconds=(int)Math.ceil(grid.pathTravelMinutes(pickupPath)*60);
        int deliverySeconds=(int)Math.ceil(grid.pathTravelMinutes(deliveryPath)*60);
        return tickCount+pickupSeconds+deliverySeconds+(order.isUrgent()?8:dispatchWindowSeconds+18);
    }
    private Restaurant findRestaurant(String name){return restaurants.stream().filter(r->r.name().equals(name)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown restaurant: "+name));}
    private void dispatch(){
        if(pending.isEmpty())return;
        int oldest=pending.stream().mapToInt(o->pendingSince.getOrDefault(o,tickCount)).min().orElse(tickCount);
        if(pending.stream().noneMatch(FoodOrder::isUrgent)&&tickCount-oldest<dispatchWindowSeconds)return;
        while(!pending.isEmpty()){
            oldest=pending.stream().mapToInt(o->pendingSince.getOrDefault(o,tickCount)).min().orElse(tickCount);
            if(pending.stream().noneMatch(FoodOrder::isUrgent)&&tickCount-oldest<dispatchWindowSeconds)return;
            FoodOrder first=pending.peek();
            Assignment solo=bestAssignment(List.of(first));
            List<FoodOrder> group=chooseBatch(first,solo);
            Assignment assignment=group.size()==1?solo:bestAssignment(group);
            if(assignment==null){
                if(!first.isUrgent()||riders.stream().anyMatch(RiderAgent::hasCapacity)||!preempt(first))return;
                continue;
            }
            group.forEach(o->{pending.remove(o);pendingSince.remove(o);});
            assign(assignment.rider(),group);
        }
    }
    private List<FoodOrder> chooseBatch(FoodOrder first,Assignment solo){
        if(solo==null||!solo.rider().hasCapacity())return List.of(first);
        List<FoodOrder> candidates=pending.stream().filter(o->o!=first)
                .sorted(Comparator.comparing((FoodOrder o)->!o.getRestaurant().name().equals(first.getRestaurant().name()))
                        .thenComparing(OrderPriority.comparator())).toList();
        Assignment sameRestaurant=null;FoodOrder sameOrder=null;Assignment other=null;FoodOrder otherOrder=null;
        for(FoodOrder candidate:candidates){
            Assignment pair=bestAssignment(List.of(first,candidate));
            if(pair==null)continue;
            Assignment candidateSolo=bestAssignment(List.of(candidate));
            if(candidateSolo==null)continue;
            int batchingToleranceMeters=first.getRestaurant().name().equals(candidate.getRestaurant().name())?2000:0;
            if(pair.addedDistanceMeters()>solo.addedDistanceMeters()+candidateSolo.addedDistanceMeters()+batchingToleranceMeters)continue;
            if(first.isUrgent()&&candidate.isUrgent()&&pair.plan().completionSeconds().getOrDefault(first,Integer.MAX_VALUE)>pair.plan().completionSeconds().getOrDefault(candidate,Integer.MAX_VALUE)+120)continue;
            if(first.getRestaurant().name().equals(candidate.getRestaurant().name())){
                if(sameRestaurant==null||pair.score()<sameRestaurant.score()){sameRestaurant=pair;sameOrder=candidate;}
            }else if(other==null||pair.score()<other.score()){other=pair;otherOrder=candidate;}
        }
        if(sameOrder!=null)return List.of(first,sameOrder);
        if(otherOrder!=null)return List.of(first,otherOrder);
        return List.of(first);
    }
    private Assignment bestAssignment(List<FoodOrder> additions){
        Assignment best=null;
        for(RiderAgent rider:riders){
            if(additions.size()>RiderAgent.CAPACITY-rider.load.size())continue;
            List<FoodOrder> trial=new ArrayList<>(rider.load);trial.addAll(additions);trial.sort(OrderPriority.comparator());
            Plan before=routePlan(rider,rider.load),after=routePlan(rider,trial);
            if(after==null||!preservesDeadlines(rider.load,before,after))continue;
            int addedDistanceMeters=after.distanceMeters()-before.distanceMeters();
            double score=after.score()-before.score();
            if(rider.load.isEmpty()&&rider.phase()==RiderAgent.Phase.RETURNING)score+=1.5;
            if(best==null||score<best.score()||(score==best.score()&&addedDistanceMeters<best.addedDistanceMeters())
                    ||(score==best.score()&&addedDistanceMeters==best.addedDistanceMeters()&&rider.rider().getName().compareTo(best.rider().rider().getName())<0))
                best=new Assignment(rider,after,addedDistanceMeters,score);
        }
        return best;
    }
    private boolean preservesDeadlines(List<FoodOrder> existing,Plan before,Plan after){
        for(FoodOrder order:after.completionSeconds().keySet()){
            int arrival=tickCount+after.completionSeconds().get(order);
            Integer deadline=deadlines.get(order);
            int oldArrival=tickCount+before.completionSeconds().getOrDefault(order,Integer.MAX_VALUE/4);
            if(existing.contains(order)&&order.isUrgent()&&deadline!=null&&oldArrival<=deadline&&arrival>deadline)return false;
        }
        for(FoodOrder order:existing){
            int old=before.completionSeconds().getOrDefault(order,0),updated=after.completionSeconds().getOrDefault(order,0);
            if(updated-old>(order.isUrgent()?120:480))return false;
        }
        return true;
    }
    private void assign(RiderAgent r,List<FoodOrder> batch){
        boolean newlyAssigned=r.load.isEmpty();
        for(FoodOrder order:batch){r.load.add(order);order.setRider(r.rider());order.setStatus(OrderStatus.CONFIRMED);}
        r.load.sort(OrderPriority.comparator());
        retarget(r,newlyAssigned);
        if(batch.size()>1)log(r.rider().getName()+" batched orders "+batch.stream().map(o->"#"+o.getId()).reduce((a,b)->a+", "+b).orElse(""));
        else if(!newlyAssigned)log(r.rider().getName()+" accepted order #"+batch.get(0).getId()+"; route recalculated");
        else log(r.rider().getName()+" assigned order #"+batch.get(0).getId());
    }
    /** Frees the newest un-picked non-urgent order when an urgent order has no free rider slot. */
    private boolean preempt(FoodOrder urgent){
        RiderAgent rider=null;FoodOrder bump=null;
        for(RiderAgent r:riders)for(FoodOrder o:r.load){
            if(o.isUrgent()||o.getStatus()==OrderStatus.OUT_FOR_DELIVERY)continue;
            if(bump==null||newer(o,bump)){bump=o;rider=r;}
        }
        if(bump==null){log("Urgent order #"+urgent.getId()+" is waiting for a rider slot");return false;}
        rider.load.remove(bump);
        bump.setRider(null);
        bump.setStatus(OrderStatus.PLACED);
        pending.add(bump);
        pendingSince.put(bump,tickCount);
        retarget(rider);
        log(rider.rider().getName()+" released order #"+bump.getId()+" for urgent order #"+urgent.getId());
        return true;
    }
    private boolean newer(FoodOrder a,FoodOrder b){int c=a.getPlacedAt().compareTo(b.getPlacedAt());return c>0||(c==0&&a.getId()>b.getId());}
    private List<Stop> plan(List<FoodOrder> load){
        ArrayList<Stop> stops=new ArrayList<>();
        for(FoodOrder o:load){
            if(o.getStatus()==OrderStatus.OUT_FOR_DELIVERY||o.getStatus()==OrderStatus.DELIVERED||o.getStatus()==OrderStatus.CANCELLED)continue;
            boolean seen=false;
            for(Stop s:stops)if(s.pickup()&&s.at().equals(o.getRestaurant().location())){seen=true;break;}
            if(!seen)stops.add(new Stop(o.getRestaurant().location(),o,true));
        }
        for(FoodOrder o:load){
            if(o.getStatus()==OrderStatus.DELIVERED||o.getStatus()==OrderStatus.CANCELLED)continue;
            stops.add(new Stop(o.getDeliveryLocation(),o,false));
        }
        return stops;
    }
    private Plan routePlan(RiderAgent rider,List<FoodOrder> load){
        List<Stop> stops=plan(load);if(stops.isEmpty())return new Plan(List.of(),0,Map.of(),0);
        return searchPlans(rider.location(),stops,new HashSet<>(),new ArrayList<>(),new HashMap<>(),0,0,null);
    }
    /**
     * Recursively explores every reachable stop order that respects pickup-before-delivery.
     * Each recursive call chooses one remaining stop, extends the partial route,
     * and keeps the lowest-scoring complete plan found among its branches.
     */
    private Plan searchPlans(Location from,List<Stop> remaining,Set<String> picked,List<Stop> route,
                             Map<FoodOrder,Integer> completions,int distanceMeters,int travelSeconds,Plan best){
        if(remaining.isEmpty()){
            double score=distanceMeters/GridMap.METERS_PER_MAP_UNIT;
            for(Map.Entry<FoodOrder,Integer> entry:completions.entrySet()){
                FoodOrder order=entry.getKey();int arrival=tickCount+entry.getValue(),lateSeconds=Math.max(0,arrival-deadlines.getOrDefault(order,arrival));
                score+=(entry.getValue()/60.0)*(order.isUrgent()?2.0:.55)
                        +(lateSeconds/60.0)*(order.isUrgent()?180:8);
            }
            Plan candidate=new Plan(List.copyOf(route),distanceMeters,Map.copyOf(completions),score);
            return best==null||candidate.score()<best.score()?candidate:best;
        }
        for(int i=0;i<remaining.size();i++){
            Stop stop=remaining.get(i);
            if(!stop.pickup()&&!picked.contains(stop.order().getRestaurant().name())&&stop.order().getStatus()!=OrderStatus.OUT_FOR_DELIVERY)continue;
            DijkstraRouter.Route leg=router.route(grid,from,stop.at());if(!leg.reachable())continue;
            ArrayList<Stop> nextRemaining=new ArrayList<>(remaining);nextRemaining.remove(i);
            Set<String> nextPicked=new HashSet<>(picked);if(stop.pickup())nextPicked.add(stop.order().getRestaurant().name());
            ArrayList<Stop> nextRoute=new ArrayList<>(route);nextRoute.add(stop);
            Map<FoodOrder,Integer> nextCompletions=new HashMap<>(completions);
            int nextTravelSeconds=travelSeconds+(int)Math.ceil(grid.pathTravelMinutes(leg.cells())*60);
            if(!stop.pickup())nextCompletions.put(stop.order(),nextTravelSeconds);
            best=searchPlans(stop.at(),nextRemaining,nextPicked,nextRoute,nextCompletions,
                    distanceMeters+leg.totalDistanceMeters(),nextTravelSeconds,best);
        }
        return best;
    }
    private void retarget(RiderAgent r){retarget(r,false);}
    private void retarget(RiderAgent r,boolean newlyAssigned){
        Plan current=routePlan(r,r.load);List<Stop> stops=current==null?List.of():current.stops();
        if(stops.isEmpty()){returnToHub(r);return;}
        Stop next=stops.get(0);
        r.target=next.at();
        r.targetPickup=next.pickup();
        r.edgeProgress=0;
        r.phase=newlyAssigned?RiderAgent.Phase.ASSIGNED:(next.pickup()?RiderAgent.Phase.TO_RESTAURANT:RiderAgent.Phase.TO_CUSTOMER);
        r.path=router.route(grid,r.location(),next.at()).cells();
        r.pathIndex=r.path.size()>1?1:0;
        r.available=false;
        r.rider().setAvailable(false);
    }
    private void idle(RiderAgent r){
        r.phase=RiderAgent.Phase.IDLE;r.load.clear();r.target=null;r.targetPickup=false;
        r.path=List.of();r.pathIndex=0;r.available=true;r.rider().setAvailable(true);
    }
    /** Send an empty rider back to its dispatch-hub staging bay. */
    private void returnToHub(RiderAgent r){
        Location station=r.station;
        if(r.location().equals(station)){idle(r);return;}
        r.target=station;
        r.targetPickup=false;
        r.edgeProgress=0;
        r.phase=RiderAgent.Phase.RETURNING;
        r.path=router.route(grid,r.location(),station).cells();
        r.pathIndex=r.path.size()>1?1:0;
        r.available=true;
        r.rider().setAvailable(true);
    }
    private void arrive(RiderAgent r){
        if(r.targetPickup){
            for(FoodOrder o:List.copyOf(r.load))
                if(o.getStatus()!=OrderStatus.OUT_FOR_DELIVERY&&o.getRestaurant().location().equals(r.target)){
                    o.setStatus(OrderStatus.OUT_FOR_DELIVERY);
                    log(r.rider().getName()+" picked up order #"+o.getId());
                }
        }else{
            for(FoodOrder o:List.copyOf(r.load))
                if(o.getStatus()!=OrderStatus.DELIVERED&&o.getDeliveryLocation().equals(r.target)){
                    o.setStatus(OrderStatus.DELIVERED);
                    r.load.remove(o);
                    deadlines.remove(o);
                    log(r.rider().getName()+" delivered order #"+o.getId());
                }
        }
        retarget(r);
    }
    /** Flattened remaining route for a rider, used by the map overlay. */
    public List<Location> remainingRoute(RiderAgent rider){
        ArrayList<Location> cells=new ArrayList<>();
        if(!rider.path.isEmpty())for(int i=Math.max(0,rider.pathIndex);i<rider.path.size();i++)cells.add(rider.path.get(i));
        Plan route=routePlan(rider,rider.load);
        List<Stop> future=new ArrayList<>(route==null?List.of():route.stops());
        if(rider.target!=null){
            for(int i=0;i<future.size();i++)if(future.get(i).at().equals(rider.target)&&future.get(i).pickup()==rider.targetPickup){future.remove(i);break;}
        }
        Location from=rider.target==null?rider.location():rider.target;
        for(Stop s:future){
            List<Location> leg=router.route(grid,from,s.at()).cells();
            for(int i=1;i<leg.size();i++)cells.add(leg.get(i));
            if(cells.isEmpty()&&leg.size()==1)cells.add(leg.get(0));
            from=s.at();
        }
        return cells;
    }
    /** Remaining path cost for one order, counting every stop before its drop-off. */
    public int remainingDistanceMeters(FoodOrder order){
        if(order.getStatus()==OrderStatus.DELIVERED||order.getStatus()==OrderStatus.CANCELLED)return 0;
        RiderAgent rider=riders.stream().filter(r->r.load.contains(order)).findFirst().orElse(null);
        if(rider==null)return router.route(grid,order.getRestaurant().location(),order.getDeliveryLocation()).totalDistanceMeters();
        int total=0;Plan route=routePlan(rider,rider.load);Location from=rider.location();
        for(Stop s:route==null?List.<Stop>of():route.stops()){
            total+=router.route(grid,from,s.at()).totalDistanceMeters();from=s.at();
            if(!s.pickup()&&s.order()==order)return total;
        }
        return total;
    }
    public double remainingTravelMinutes(FoodOrder order){
        if(order.getStatus()==OrderStatus.DELIVERED||order.getStatus()==OrderStatus.CANCELLED)return 0;
        RiderAgent rider=riders.stream().filter(r->r.load.contains(order)).findFirst().orElse(null);
        if(rider==null){
            List<Location> path=router.route(grid,order.getRestaurant().location(),order.getDeliveryLocation()).cells();
            return grid.pathTravelMinutes(path);
        }
        double total=0;Plan route=routePlan(rider,rider.load);Location from=rider.location();
        for(Stop s:route==null?List.<Stop>of():route.stops()){
            total+=grid.pathTravelMinutes(router.route(grid,from,s.at()).cells());from=s.at();
            if(!s.pickup()&&s.order()==order)return total;
        }
        return total;
    }
    /** Remaining grid cells for one order, counting every stop before its drop-off. */
    public int remainingNodes(FoodOrder order){
        if(order.getStatus()==OrderStatus.DELIVERED||order.getStatus()==OrderStatus.CANCELLED)return 0;
        RiderAgent rider=riders.stream().filter(r->r.load.contains(order)).findFirst().orElse(null);
        if(rider==null)return Math.max(0,router.route(grid,order.getRestaurant().location(),order.getDeliveryLocation()).cells().size()-1);
        int total=0;Plan route=routePlan(rider,rider.load);Location from=rider.location();
        for(Stop s:route==null?List.<Stop>of():route.stops()){
            total+=Math.max(0,router.route(grid,from,s.at()).cells().size()-1);from=s.at();
            if(!s.pickup()&&s.order()==order)return total;
        }
        return total;
    }
    public boolean cancelOrder(int id){
        FoodOrder o=byId.get(id);
        if(o==null||o.getStatus()==OrderStatus.OUT_FOR_DELIVERY||o.getStatus()==OrderStatus.DELIVERED||o.getStatus()==OrderStatus.CANCELLED)return false;
        pending.remove(o);
        pendingSince.remove(o);
        for(RiderAgent r:riders)if(r.load.remove(o)){
            if(r.load.isEmpty())returnToHub(r);else retarget(r);
        }
        o.setRider(null);
        o.setStatus(OrderStatus.CANCELLED);
        deadlines.remove(o);
        log("Order #"+id+" cancelled");
        dispatch();
        notifyListeners();
        return true;
    }
    /** Advances dispatch time and simulation statuses by one second, without moving riders. */
    public void stepClock(){
        tickCount++;
        for(RiderAgent r:riders)if(r.phase==RiderAgent.Phase.ASSIGNED)
            r.phase=r.targetPickup?RiderAgent.Phase.TO_RESTAURANT:RiderAgent.Phase.TO_CUSTOMER;
        dispatch();
        notifyListeners();
    }
    /** Advances rider positions smoothly by elapsed real time, carrying movement across vertices. */
    public void advanceRiderMovement(double elapsedSeconds){
        if(elapsedSeconds<=0)return;
        boolean reachedStop=false;
        for(RiderAgent r:riders){
            if(r.phase==RiderAgent.Phase.ASSIGNED)
                r.phase=r.targetPickup?RiderAgent.Phase.TO_RESTAURANT:RiderAgent.Phase.TO_CUSTOMER;
            double remainingSeconds=elapsedSeconds;
            int transitions=0;
            while(remainingSeconds>0&&transitions<GridMap.COLS*GridMap.ROWS){
                if(r.phase==RiderAgent.Phase.IDLE)break;
                if(r.target!=null&&r.location().equals(r.target)){
                    arrive(r);reachedStop=true;transitions++;continue;
                }
                if(r.pathIndex>=r.path.size())break;
                Location from=r.location(),next=r.path.get(r.pathIndex);
                int distance=grid.edgeDistanceMeters(from,next);
                double speed=RIDER_SPEED_METERS_PER_SECOND*grid.edgeSpeedFactor(from,next);
                double availableDistance=distance*(1-r.edgeProgress);
                double secondsToNext=availableDistance/speed;
                if(remainingSeconds<secondsToNext){
                    r.edgeProgress+=remainingSeconds*speed/distance;
                    remainingSeconds=0;
                }else{
                    remainingSeconds-=secondsToNext;
                    r.previousLocation=from;
                    r.rider().setLocation(next);
                    r.distanceTravelledMeters+=distance;
                    r.pathIndex++;
                    r.edgeProgress=0;
                    r.moveStartedNanos=System.nanoTime();
                    transitions++;
                    if(next.equals(r.target)){arrive(r);reachedStop=true;}
                }
            }
        }
        if(reachedStop){dispatch();notifyListeners();}
    }
    /** Advances one rider node per tick for step-based simulation callers. */
    public void step(){
        tickCount++;
        List<RiderAgent> stable=riders.stream().sorted(Comparator.comparing(r->r.rider().getName())).toList();
        for(RiderAgent r:stable){
            if(r.phase==RiderAgent.Phase.ASSIGNED)r.phase=r.targetPickup?RiderAgent.Phase.TO_RESTAURANT:RiderAgent.Phase.TO_CUSTOMER;
            if(r.phase==RiderAgent.Phase.IDLE)continue;
            if(r.target!=null&&r.location().equals(r.target))arrive(r);
            if(r.phase==RiderAgent.Phase.IDLE)continue;
            if(r.pathIndex<r.path.size()){
                r.previousLocation=r.location();
                Location next=r.path.get(r.pathIndex++);
                r.distanceTravelledMeters+=grid.edgeDistanceMeters(r.location(),next);
                r.rider().setLocation(next);
                r.moveStartedNanos=System.nanoTime();
                r.edgeProgress=0;
                if(r.location().equals(r.target))arrive(r);
            }
        }
        dispatch();notifyListeners();
    }
    public void reset(){
        tickCount=0;nextId=1001;orders.clear();byId.clear();pending.clear();pendingSince.clear();deadlines.clear();events.clear();
        for(int i=0;i<riders.size();i++){
            RiderAgent r=riders.get(i);
            r.rider().setLocation(DemoMapLayout.RIDERS.get(i));r.rider().setAvailable(true);
            r.available=true;r.phase=RiderAgent.Phase.IDLE;r.load.clear();r.target=null;r.targetPickup=false;
            r.path=List.of();r.pathIndex=0;r.previousLocation=r.location();r.moveStartedNanos=0;r.edgeProgress=0;r.distanceTravelledMeters=0;
        }
        notifyListeners();
    }
    private void log(String e){events.addFirst(e);while(events.size()>50)events.removeLast();} private void notifyListeners(){for(Runnable l:List.copyOf(listeners))l.run();}
}
