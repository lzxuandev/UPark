package com.assignment.upark;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
//To adapt the permits into the activity_permit_items.xml cards
public class PermitAdapter extends RecyclerView.Adapter<PermitAdapter.PermitHolder> {

        private final List<PermitObjectActivity> items = new ArrayList<>();

        //Displays one activity_permit_items.xml card for each permit

        public void setPermits(List<PermitObjectActivity> permits){
            items.clear();
            if (permits != null){
                items.addAll(permits);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public PermitHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row= LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.activity_permit_items,parent,false);

            return new PermitHolder(row);
        }

        //to get the permit depending on its position, and fill the textview with the permit's info
        @Override
        public void onBindViewHolder(@NonNull PermitHolder holder, int position){
            PermitObjectActivity permit=items.get(position);

            holder.plate.setText(permit.getVehiclePlate());
            holder.status.setText(permit.getDisplayStatus());

            if(PermitObjectActivity.TYPE_SHORT.equals(permit.getPermitType())){
                holder.status.setText("Short-Term Permit");
            } else if(PermitObjectActivity.TYPE_LONG.equals(permit.getPermitType())){
                holder.status.setText("Long-Term Permit");
            } else{
                holder.status.setText("Permit Type Unavailable");
            }
            Date expiryDate=permit.getExpiryDate();

            if(expiryDate==null){
                holder.expiry.setText("Expiry Date Unavailable");
            }else{
                String dateFormat=new SimpleDateFormat(
                        "d MMM yyyy",
                        Locale.getDefault()
                ).format(expiryDate);

                holder.expiry.setText("Expires: "+dateFormat);
            }
        }

        //to get the number of permits that exist
        @Override
        public int getItemCount(){
            return items.size();
        }
        static class PermitHolder extends RecyclerView.ViewHolder {
            final TextView plate;
            final TextView status;
            final TextView permitType;
            final TextView expiry;

            PermitHolder(@NonNull View itemView) {
                super(itemView);

                plate=itemView.findViewById(R.id.vehiclePlate);
                status=itemView.findViewById(R.id.permitStatus);
                permitType=itemView.findViewById(R.id.permitType);
                expiry=itemView.findViewById(R.id.expiryDate);
            }
        }
}
