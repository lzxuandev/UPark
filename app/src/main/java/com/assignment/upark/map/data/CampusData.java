package com.assignment.upark.map.data;

import com.assignment.upark.map.model.Destination;

import java.util.ArrayList;
import java.util.List;

public class CampusData {

    public static List<Destination> getAll() {
        List<Destination> list = new ArrayList<>();

        // ---------------- Faculties and teaching blocks ----------------
        list.add(new Destination("FICT (Block N)", "Faculty of ICT", "Faculty", 4.338738, 101.136697, true));
        list.add(new Destination("FBF", "Faculty of Business and Finance", "Faculty", 4.340251, 101.143548, true));
        list.add(new Destination("FEGT", "Faculty of Engineering and Green Technology", "Faculty", 4.338696, 101.143721, false));
        list.add(new Destination("FSc", "Faculty of Science", "Faculty", 4.337789, 101.143827, true));
        list.add(new Destination("Block J", "Engineering Workshop", "Faculty", 4.341243, 101.144268, false));
        list.add(new Destination("Lecture Complex I (Block I)", "IDK lecture halls", "Lecture", 4.340788, 101.142585, false));
        list.add(new Destination("Lecture Complex II (LDK)", "Lecture halls", "Lecture", 4.341703, 101.140060, false));
        list.add(new Destination("Learning Complex I (Block B)", "Learning Complex I", "Lecture", 4.336255, 101.141213, false));

        // ---------------- Campus facilities ----------------
        list.add(new Destination("Library", "Main campus library", "Library", 4.339794, 101.143074, true));
        list.add(new Destination("Cafeteria", "Main cafeteria", "Food", 4.338300, 101.144075, true));
        list.add(new Destination("ZUS Coffee", "Student Pavilion I", "Food", 4.337193, 101.142208, false));
        list.add(new Destination("Student Pavilion II", "Student area", "Food", 4.342162, 101.141208, false));
        list.add(new Destination("UTAR Eastgate", "East gate", "Gate", 4.337369, 101.145321, false));
        list.add(new Destination("UTAR Kampar Campus", "Main campus point", "Gate", 4.334944, 101.135191, false));
        list.add(new Destination("Sport Complex", "UTAR Kampar sport complex", "Sports", 4.337085, 101.133902, false));
        list.add(new Destination("Dewan Tun Dr Ling Liong Sik", "Main hall", "Hall", 4.340332, 101.137705, false));
        list.add(new Destination("Heritage Building", "Heritage building", "Facility", 4.335499, 101.141171, false));
        list.add(new Destination("ECDC", "E-Commerce Delivery Centre", "Facility", 4.338830, 101.143404, false));

        // ---------------- Offices and services ----------------
        list.add(new Destination("Block F (Administration)", "University Administration Block", "Office", 4.339623, 101.143647, false));
        list.add(new Destination("DSA", "Department of Student Affairs", "Office", 4.337053, 101.141960, false));
        list.add(new Destination("DSS", "Department of Safety and Security", "Office", 4.337357, 101.142612, false));
        list.add(new Destination("UTAR Hospital", "UTAR Hospital, Kampar", "Health", 4.335339, 101.134424, false));
        list.add(new Destination("CFS", "CFS, UTAR Kampar", "Office", 4.334949, 101.141114, false));

        // ---------------- Parking zones ----------------
        list.add(new Destination("Zone A", "Parking zone", "Parking", 4.334211, 101.140313, false));
        list.add(new Destination("Zone B", "Parking zone", "Parking", 4.335053, 101.141851, false));
        list.add(new Destination("Zone C", "Parking zone", "Parking", 4.336185, 101.141964, false));
        list.add(new Destination("Zone F", "Parking zone", "Parking", 4.337396, 101.143961, true));
        list.add(new Destination("Zone G", "Parking zone", "Parking", 4.339070, 101.143379, false));
        list.add(new Destination("Zone L", "Parking zone", "Parking", 4.342301, 101.140615, false));
        list.add(new Destination("Zone M", "Parking zone", "Parking", 4.342339, 101.139155, false));
        list.add(new Destination("Zone N", "Parking zone", "Parking", 4.340549, 101.136780, false));
        list.add(new Destination("Zone P", "Parking zone", "Parking", 4.339070, 101.136114, false));
        list.add(new Destination("Zone SC", "Parking zone", "Parking", 4.336518, 101.135738, false));
        list.add(new Destination("FBF Parking Lot", "Faculty of Business and Finance parking", "Parking", 4.341173, 101.143538, false));

        return list;
    }
}